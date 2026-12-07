package no.nav.tilleggsstonader.integrasjoner.fullmakt

import com.github.tomakehurst.wiremock.client.WireMock.badRequest
import com.github.tomakehurst.wiremock.client.WireMock.equalToJson
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.serverError
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.verify
import no.nav.tilleggsstonader.integrasjoner.IntegrationTest
import no.nav.tilleggsstonader.integrasjoner.util.FileUtil
import no.nav.tilleggsstonader.kontrakter.felles.JsonMapperProvider.jsonMapper
import no.nav.tilleggsstonader.kontrakter.fullmakt.FullmektigDto
import no.nav.tilleggsstonader.libs.test.httpclient.ProblemDetailUtil.catchProblemDetailException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.test.context.TestPropertySource
import org.springframework.web.client.exchange
import tools.jackson.module.kotlin.readValue

@TestPropertySource(properties = ["clients.repr-api.uri=http://localhost:28085"])
class FullmaktControllerTest : IntegrationTest() {
    private val fullmaktsgiverIdent = "12345678910"
    private val fullmektigIdent = "30515505985"

    @BeforeEach
    fun setUp() {
        headers.setBearerAuth(onBehalfOfToken())
        headers.set("Content-Type", "application/json")
    }

    @Test
    fun `henter aktive fullmaktsforhold fra v2 og mapper lesetemaer uten krav om skriverettighet`() {
        stubResponse(HttpStatus.OK)
        val response = kallFullmektige()
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val body = requireNotNull(response.body)
        val fullmektige = jsonMapper.readValue<List<FullmektigDto>>(body)
        assertThat(fullmektige).hasSize(1)
        assertThat(fullmektige.single().fullmektigIdent).isEqualTo(fullmektigIdent)
        assertThat(fullmektige.single().temaer).containsExactlyInAnyOrder("TSO", "TSR", "AAP")
        val felter =
            jsonMapper
                .readTree(body)
                .first()
                .propertyNames()
                .toSet()
        assertThat(felter).containsExactlyInAnyOrder("fullmektigIdent", "temaer")
        verify(
            postRequestedFor(urlEqualTo(REPR_V2_PATH))
                .withRequestBody(equalToJson("""{"ident":"$fullmaktsgiverIdent"}""")),
        )
    }

    @Test
    fun `returnerer tom liste når REPR ikke har aktive fullmaktsforhold`() {
        stubFor(post(REPR_V2_PATH).willReturn(okJson("[]")))

        val response = kallFullmektige()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(jsonMapper.readValue<List<FullmektigDto>>(requireNotNull(response.body))).isEmpty()
    }

    @Test
    fun `beholder fullmaktsforhold med tomme rettigheter i integrasjoner`() {
        stubFor(
            post(REPR_V2_PATH).willReturn(
                okJson(
                    """
                    [{
                        "fullmaktsgiver": "$fullmaktsgiverIdent",
                        "fullmektig": "$fullmektigIdent",
                        "leserettigheter": [],
                        "skriverettigheter": []
                    }]
                    """.trimIndent(),
                ),
            ),
        )

        val response = kallFullmektige()

        assertThat(jsonMapper.readValue<List<FullmektigDto>>(requireNotNull(response.body))).containsExactly(
            FullmektigDto(fullmektigIdent = fullmektigIdent, temaer = emptyList()),
        )
    }

    @Test
    fun `skal svare med problem detail i tilfelle klientfeil`() {
        stubResponse(HttpStatus.BAD_REQUEST)
        val response =
            catchProblemDetailException {
                kallFullmektige()
            }
        assertThat(response.httpStatus).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.detail.detail).contains("Kunne ikke hente ut fullmakter fra REPR")
    }

    @Test
    fun `skal svare med problem detail i tilfelle serverfeil`() {
        stubResponse(HttpStatus.INTERNAL_SERVER_ERROR)
        val response =
            catchProblemDetailException {
                kallFullmektige()
            }
        assertThat(response.httpStatus).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
        assertThat(response.detail.detail).contains("Kunne ikke hente ut fullmakter fra REPR")
    }

    private fun kallFullmektige(): ResponseEntity<String> {
        val identRequestJson =
            """
            {
                "ident": "$fullmaktsgiverIdent"
            }
            """.trimIndent()

        return restTemplate.exchange<String>(
            localhost("/api/fullmakt/fullmektige"),
            HttpMethod.POST,
            HttpEntity(identRequestJson, headers),
        )
    }
}

private fun stubResponse(responseType: HttpStatus) {
    val response =
        when (responseType) {
            HttpStatus.OK -> okJson(FullmaktResponseStubs.ok)
            HttpStatus.INTERNAL_SERVER_ERROR -> serverError().withBody(FullmaktResponseStubs.internalServerError)
            HttpStatus.BAD_REQUEST -> badRequest().withBody(FullmaktResponseStubs.badRequest)
            else -> throw NotImplementedError("Har ikke laget testrespons for $responseType")
        }

    stubFor(
        post(REPR_V2_PATH)
            .willReturn(
                response.withHeader("Content-Type", "application/json"),
            ),
    )
}

private const val REPR_V2_PATH = "/api/v2/internbruker/fullmakt/kan-representeres-av"

private object FullmaktResponseStubs {
    val ok: String = FileUtil.readFile("fullmakt/ok.json")
    val internalServerError: String = FileUtil.readFile("fullmakt/internal-server-error.json")
    val badRequest: String = FileUtil.readFile("fullmakt/bad-request.json")
}

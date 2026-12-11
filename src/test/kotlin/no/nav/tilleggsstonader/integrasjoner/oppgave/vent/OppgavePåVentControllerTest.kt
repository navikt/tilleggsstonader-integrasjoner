package no.nav.tilleggsstonader.integrasjoner.oppgave.vent

import com.github.tomakehurst.wiremock.client.WireMock.absent
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.patch
import com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.verify
import no.nav.security.mock.oauth2.MockOAuth2Server
import no.nav.tilleggsstonader.integrasjoner.IntegrationTest
import no.nav.tilleggsstonader.integrasjoner.oppgave.testOppgave
import no.nav.tilleggsstonader.kontrakter.felles.JsonMapperProvider.jsonMapper
import no.nav.tilleggsstonader.kontrakter.oppgave.FinnMappeResponseDto
import no.nav.tilleggsstonader.kontrakter.oppgave.MappeDto
import no.nav.tilleggsstonader.kontrakter.oppgave.OppgaveMappe
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.OppdaterPåVentRequest
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.SettPåVentRequest
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.SettPåVentResponse
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.TaAvVentRequest
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.TaAvVentSystemRequest
import no.nav.tilleggsstonader.libs.test.httpclient.ProblemDetailUtil.catchProblemDetailException
import no.nav.tilleggsstonader.libs.utils.dato.januar
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.test.context.TestPropertySource
import org.springframework.web.client.exchange
import java.time.Duration
import java.time.LocalDate
import java.util.Optional

@TestPropertySource(properties = ["clients.oppgave.uri=http://localhost:28085"])
class OppgavePåVentControllerTest : IntegrationTest() {
    @Autowired
    private lateinit var tokenServer: MockOAuth2Server

    private val oppgave =
        testOppgave(
            id = OPPGAVE_ID,
            versjon = 1,
            tildeltEnhetsnr = ENHET,
            tilordnetRessurs = SAKSBEHANDLER,
        )

    private val mapper =
        listOf(
            MappeDto(MAPPE_ID_PÅ_VENT, OppgaveMappe.PÅ_VENT.navn.first(), ENHET),
            MappeDto(MAPPE_ID_KLAR, OppgaveMappe.KLAR.navn.first(), ENHET),
        )

    @BeforeEach
    fun setUp() {
        headers.setBearerAuth(onBehalfOfToken(saksbehandler = SAKSBEHANDLER))
        stubFor(get(GET_MAPPE_URL).willReturn(okJson(jsonMapper.writeValueAsString(FinnMappeResponseDto(2, mapper)))))
        stubFor(
            patch(urlEqualTo(PATCH_OPPGAVE_URL))
                .willReturn(okJson(jsonMapper.writeValueAsString(oppgave.copy(versjon = 2)))),
        )
    }

    @Nested
    inner class SettPåVent {
        @BeforeEach
        fun setUp() {
            stubFor(get(GET_OPPGAVE_URL).willReturn(okJson(jsonMapper.writeValueAsString(oppgave))))
        }

        @Test
        fun `skal sette behandling på vent`() {
            val response =
                settPåVent(SettPåVentRequest(OPPGAVE_ID, "kommentar", LocalDate.now().plusDays(7), false, ENHET))

            assertThat(response.oppgaveId).isEqualTo(OPPGAVE_ID)
            assertThat(response.oppgaveVersjon).isEqualTo(2)
        }

        @Test
        fun `skal feile hvis man ikke er eier av oppgaven`() {
            stubFor(
                get(GET_OPPGAVE_URL).willReturn(
                    okJson(jsonMapper.writeValueAsString(oppgave.copy(tilordnetRessurs = "annenSaksbehandler"))),
                ),
            )

            val exception =
                catchProblemDetailException {
                    settPåVent(SettPåVentRequest(OPPGAVE_ID, null, LocalDate.now().plusDays(7), false, ENHET))
                }

            assertThat(exception.httpStatus).isEqualTo(HttpStatus.BAD_REQUEST)
            assertThat(exception.detail.detail).contains("Kan ikke sette behandling på vent når noen andre eier oppgaven")
        }
    }

    @Nested
    inner class OppdaterSettPåVent {
        @BeforeEach
        fun setUp() {
            stubFor(get(GET_OPPGAVE_URL).willReturn(okJson(jsonMapper.writeValueAsString(oppgave))))
        }

        @Test
        fun `skal oppdatere behandling på vent`() {
            val response =
                oppdaterSettPåVent(
                    OppdaterPåVentRequest(
                        OPPGAVE_ID,
                        1,
                        "ny kommentar",
                        LocalDate.now().plusDays(14),
                        false,
                        ENHET,
                    ),
                )

            assertThat(response.oppgaveId).isEqualTo(OPPGAVE_ID)
            assertThat(response.oppgaveVersjon).isEqualTo(2)
        }

        @Test
        fun `skal feile hvis man ikke er eier av oppgaven`() {
            stubFor(
                get(GET_OPPGAVE_URL).willReturn(
                    okJson(jsonMapper.writeValueAsString(oppgave.copy(tilordnetRessurs = "annenSaksbehandler"))),
                ),
            )

            val exception =
                catchProblemDetailException {
                    oppdaterSettPåVent(
                        OppdaterPåVentRequest(
                            OPPGAVE_ID,
                            1,
                            null,
                            LocalDate.now().plusDays(14),
                            false,
                            ENHET,
                        ),
                    )
                }

            assertThat(exception.httpStatus).isEqualTo(HttpStatus.BAD_REQUEST)
            assertThat(exception.detail.detail).contains("Kan ikke oppdatere behandling på vent når noen andre eier oppgaven")
        }
    }

    @Nested
    inner class TaAvVent {
        @BeforeEach
        fun setUp() {
            stubFor(
                get(GET_OPPGAVE_URL).willReturn(
                    okJson(jsonMapper.writeValueAsString(oppgave.copy(mappeId = Optional.of(MAPPE_ID_PÅ_VENT)))),
                ),
            )
        }

        @Test
        fun `skal ta behandling av vent`() {
            val response = taAvVent(TaAvVentRequest(OPPGAVE_ID, null, true, LocalDate.now(), ENHET))

            assertThat(response.oppgaveId).isEqualTo(OPPGAVE_ID)
            assertThat(response.oppgaveVersjon).isEqualTo(2)
        }

        @Test
        fun `skal feile hvis annen saksbehandler eier oppgaven`() {
            stubFor(
                get(GET_OPPGAVE_URL).willReturn(
                    okJson(
                        jsonMapper.writeValueAsString(
                            oppgave.copy(
                                tilordnetRessurs = "annenSaksbehandler",
                                mappeId = Optional.of(MAPPE_ID_PÅ_VENT),
                            ),
                        ),
                    ),
                ),
            )

            val exception =
                catchProblemDetailException {
                    taAvVent(TaAvVentRequest(OPPGAVE_ID, null, false, LocalDate.now(), ENHET))
                }

            assertThat(exception.httpStatus).isEqualTo(HttpStatus.BAD_REQUEST)
            assertThat(exception.detail.detail).contains("Kan ikke ta behandling av vent når noen andre eier oppgaven")
        }
    }

    @Nested
    inner class TaAvVentSystem {
        private val request =
            TaAvVentSystemRequest(
                oppgaveId = OPPGAVE_ID,
                kommentar = "Annen behandling er ferdigstilt",
                frist = 10 januar 2026,
            )

        @BeforeEach
        fun systemoppsett() {
            headers.setBearerAuth(systemToken())
            stubFor(
                get(GET_OPPGAVE_URL).willReturn(
                    okJson(
                        jsonMapper.writeValueAsString(
                            oppgave.copy(mappeId = Optional.of(MAPPE_ID_PÅ_VENT), beskrivelse = "Tidligere beskrivelse"),
                        ),
                    ),
                ),
            )
        }

        @ParameterizedTest
        @CsvSource(
            "true, prod-gcp:tilleggsstonader:tilleggsstonader-sak",
            "false, prod-gcp:tilleggsstonader:tilleggsstonader-sak",
        )
        fun `skal ta av vent uten å endre eier`(
            tildelt: Boolean,
            applikasjon: String,
        ) {
            headers.setBearerAuth(systemToken(claims = systemClaims() + ("azp_name" to applikasjon)))
            stubFor(
                get(GET_OPPGAVE_URL).willReturn(
                    okJson(jsonMapper.writeValueAsString(oppgave.copy(tilordnetRessurs = if (tildelt) SAKSBEHANDLER else null))),
                ),
            )

            val response = taAvVentSystem(request)

            assertThat(response.oppgaveId).isEqualTo(OPPGAVE_ID)
            assertThat(response.oppgaveVersjon).isEqualTo(2)
            verify(
                patchRequestedFor(urlEqualTo(PATCH_OPPGAVE_URL))
                    .withRequestBody(matchingJsonPath("$.tilordnetRessurs", absent()))
                    .withRequestBody(matchingJsonPath("$.mappeId", equalTo(MAPPE_ID_KLAR.toString())))
                    .withRequestBody(matchingJsonPath("$.versjon", equalTo("1")))
                    .withRequestBody(matchingJsonPath("$.fristFerdigstillelse", equalTo("2026-01-10")))
                    .withRequestBody(matchingJsonPath("$.endretAvEnhetsnr", equalTo("9999"))),
            )
        }

        @ParameterizedTest
        @ValueSource(longs = [0, -1])
        fun `skal avvise ugyldig oppgave-ID`(oppgaveId: Long) {
            val feil = catchProblemDetailException { taAvVentSystem(request.copy(oppgaveId = oppgaveId)) }

            assertThat(feil.httpStatus).isEqualTo(HttpStatus.BAD_REQUEST)
            verifiserIngenOppgavekall()
        }

        private fun verifiserIngenOppgavekall() {
            verify(0, getRequestedFor(urlEqualTo(GET_OPPGAVE_URL)))
            verify(0, patchRequestedFor(urlEqualTo(PATCH_OPPGAVE_URL)))
        }
    }

    private fun systemClaims(): Map<String, Any> =
        mapOf(
            "idtyp" to "app",
            "azp" to "00000000-0000-0000-0000-000000000001",
            "azp_name" to "dev-gcp:tilleggsstonader:tilleggsstonader-sak",
        )

    private fun systemToken(
        claims: Map<String, Any> = systemClaims(),
        audience: String = "aud-localhost",
        issuer: String = "azuread",
        expiry: Duration = Duration.ofHours(1),
    ): String =
        tokenServer
            .anyToken(
                issuerUrl = tokenServer.issuerUrl(issuer),
                claims = claims + mapOf("sub" to "sak", "aud" to audience),
                expiry = expiry,
            ).serialize()

    private fun taAvVentSystem(request: TaAvVentSystemRequest): SettPåVentResponse =
        restTemplate
            .exchange<SettPåVentResponse>(
                localhost("$VENT_URL/ta-av-vent-system"),
                HttpMethod.POST,
                HttpEntity(request, headers),
            ).body!!

    private fun settPåVent(request: SettPåVentRequest): SettPåVentResponse =
        restTemplate
            .exchange<SettPåVentResponse>(
                localhost("$VENT_URL/sett-pa-vent"),
                HttpMethod.POST,
                HttpEntity(request, headers),
            ).body!!

    private fun oppdaterSettPåVent(request: OppdaterPåVentRequest): SettPåVentResponse =
        restTemplate
            .exchange<SettPåVentResponse>(
                localhost("$VENT_URL/oppdater-pa-vent"),
                HttpMethod.POST,
                HttpEntity(request, headers),
            ).body!!

    private fun taAvVent(request: TaAvVentRequest): SettPåVentResponse =
        restTemplate
            .exchange<SettPåVentResponse>(
                localhost("$VENT_URL/ta-av-vent"),
                HttpMethod.POST,
                HttpEntity(request, headers),
            ).body!!

    companion object {
        private const val OPPGAVE_ID = 315488374L
        private const val ENHET = "4812"
        private const val SAKSBEHANDLER = "julenissen"
        private val MAPPE_ID_PÅ_VENT = 10L
        private val MAPPE_ID_KLAR = 20L
        private const val VENT_URL = "/api/oppgave/vent"
        private const val GET_OPPGAVE_URL = "/api/v1/oppgaver/$OPPGAVE_ID"
        private const val PATCH_OPPGAVE_URL = "/api/v1/oppgaver/$OPPGAVE_ID"
        private const val GET_MAPPE_URL = "/api/v1/mapper?enhetsnr=$ENHET&limit=1000"
    }
}

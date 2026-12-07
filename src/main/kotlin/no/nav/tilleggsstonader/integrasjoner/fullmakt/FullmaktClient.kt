package no.nav.tilleggsstonader.integrasjoner.fullmakt

import no.nav.tilleggsstonader.integrasjoner.infrastruktur.exception.OppslagException
import no.nav.tilleggsstonader.integrasjoner.infrastruktur.exception.OppslagException.Level.MEDIUM
import no.nav.tilleggsstonader.kontrakter.felles.IdentRequest
import no.nav.tilleggsstonader.kontrakter.fullmakt.FullmektigDto
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import org.springframework.web.util.UriComponentsBuilder
import java.net.URI

@Component
class FullmaktClient(
    @Value("\${clients.repr-api.uri}") private val baseUrl: URI,
    @Qualifier("restClientAzureClientCredential") private val restClient: RestClient,
) {
    fun hentFullmektige(fullmaktsgiversIdent: IdentRequest): List<FullmektigDto> {
        val uri =
            UriComponentsBuilder
                .fromUri(baseUrl)
                .pathSegment("api", "v2", "internbruker", "fullmakt", "kan-representeres-av")
                .encode()
                .toUriString()

        return try {
            val fullmaktsforhold =
                restClient
                    .post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(fullmaktsgiversIdent)
                    .retrieve()
                    .body<List<FullmaktsforholdResponse>>()
                    ?: error("Mangler responsbody fra REPR")
            fullmaktsforhold.map { it.tilFullmektigDto() }
        } catch (ex: RestClientResponseException) {
            throw OppslagException(
                message = "Kunne ikke hente ut fullmakter fra REPR",
                kilde = "hentFullmektige",
                level = MEDIUM,
                httpStatus = ex.statusCode,
                error = ex,
                sensitiveInfo = "ident: $fullmaktsgiversIdent",
            )
        }
    }
}

private data class FullmaktsforholdResponse(
    val fullmaktsgiver: String,
    val fullmektig: String,
    val leserettigheter: Set<String>,
    val skriverettigheter: Set<String>,
) {
    fun tilFullmektigDto(): FullmektigDto =
        FullmektigDto(
            fullmektigIdent = fullmektig,
            temaer = leserettigheter.toList(),
        )
}

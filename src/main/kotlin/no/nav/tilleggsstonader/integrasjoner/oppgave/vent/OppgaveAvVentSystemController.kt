package no.nav.tilleggsstonader.integrasjoner.oppgave.vent

import no.nav.security.token.support.core.api.ProtectedWithClaims
import no.nav.security.token.support.spring.SpringTokenValidationContextHolder
import no.nav.tilleggsstonader.integrasjoner.infrastruktur.exception.ApiFeil
import no.nav.tilleggsstonader.integrasjoner.util.EksternApplikasjon
import no.nav.tilleggsstonader.integrasjoner.util.SikkerhetsContext
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.SettPåVentResponse
import no.nav.tilleggsstonader.kontrakter.oppgave.vent.TaAvVentSystemRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@ProtectedWithClaims(issuer = "azuread")
@RequestMapping(OppgaveAvVentSystemController.PATH)
class OppgaveAvVentSystemController(
    private val settPåVentService: SettPåVentService,
) {
    @PostMapping
    fun taAvVentSystem(
        @RequestBody request: TaAvVentSystemRequest,
    ): SettPåVentResponse {
        val claims = SpringTokenValidationContextHolder().getTokenValidationContext().getClaims("azuread")
        if (claims.get("idtyp") != "app" || !SikkerhetsContext.kallKommerFra(EksternApplikasjon.TILLEGGSSTONADER_SAK)) {
            throw ApiFeil("Kun systemkall fra sak kan ta oppgaver automatisk av vent", HttpStatus.FORBIDDEN)
        }
        if (request.oppgaveId <= 0) {
            throw ApiFeil("Oppgave-ID må være positiv", HttpStatus.BAD_REQUEST)
        }
        return settPåVentService.taAvVentSystem(request = request)
    }

    companion object {
        const val PATH = "/api/oppgave/vent/ta-av-vent-system"
    }
}

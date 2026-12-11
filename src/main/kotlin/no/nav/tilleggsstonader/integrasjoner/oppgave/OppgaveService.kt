package no.nav.tilleggsstonader.integrasjoner.oppgave

import DatoFormat
import com.fasterxml.jackson.annotation.JsonInclude
import no.nav.tilleggsstonader.integrasjoner.infrastruktur.exception.OppslagException
import no.nav.tilleggsstonader.integrasjoner.infrastruktur.exception.OppslagException.Level
import no.nav.tilleggsstonader.integrasjoner.util.SikkerhetsContext
import no.nav.tilleggsstonader.kontrakter.oppgave.FinnMappeRequest
import no.nav.tilleggsstonader.kontrakter.oppgave.FinnMappeResponseDto
import no.nav.tilleggsstonader.kontrakter.oppgave.FinnOppgaveRequest
import no.nav.tilleggsstonader.kontrakter.oppgave.FinnOppgaveResponseDto
import no.nav.tilleggsstonader.kontrakter.oppgave.MappeDto
import no.nav.tilleggsstonader.kontrakter.oppgave.Oppgave
import no.nav.tilleggsstonader.kontrakter.oppgave.OppgaveMappe
import no.nav.tilleggsstonader.kontrakter.oppgave.OpprettOppgaveRequest
import no.nav.tilleggsstonader.kontrakter.oppgave.StatusEnum
import no.nav.tilleggsstonader.libs.log.SecureLogger.secureLogger
import no.nav.tilleggsstonader.libs.spring.cache.getValue
import org.slf4j.LoggerFactory
import org.springframework.cache.CacheManager
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Service
class OppgaveService(
    private val oppgaveClient: OppgaveClient,
    private val cacheManager: CacheManager,
) {
    private val logger = LoggerFactory.getLogger(OppgaveService::class.java)

    fun finnOppgaver(finnOppgaveRequest: FinnOppgaveRequest): FinnOppgaveResponseDto = oppgaveClient.finnOppgaver(finnOppgaveRequest)

    fun hentOppgave(oppgaveId: Long): Oppgave = oppgaveClient.finnOppgaveMedId(oppgaveId)

    fun patchOppgave(patchOppgave: Oppgave): Oppgave = oppgaveClient.oppdaterOppgave(patchOppgave)

    fun fordelOppgave(
        oppgaveId: Long,
        saksbehandler: String?,
        versjon: Int?,
        endretAvEnhetsnr: String?,
    ): Oppgave {
        val oppgave = oppgaveClient.finnOppgaveMedId(oppgaveId)
        logger.info("Fordeler oppgave=$oppgaveId")
        secureLogger.info("Fordeler oppgave=$oppgaveId fra ${oppgave.tilordnetRessurs ?: "<ingen>"} til ${saksbehandler ?: "<ingen>"}")

        if (oppgave.status === StatusEnum.FERDIGSTILT) {
            throw OppslagException(
                "Kan ikke fordele oppgave=$oppgaveId som allerede er ferdigstilt",
                "Oppgave.fordelOppgave",
                Level.LAV,
                HttpStatus.BAD_REQUEST,
            )
        }

        if (versjon != null && versjon != oppgave.versjon) {
            throw OppslagException(
                "Kan ikke fordele oppgave=$oppgaveId fordi det finnes en nyere versjon av oppgaven.",
                "Oppgave.fordelOppgave",
                Level.LAV,
                HttpStatus.CONFLICT,
            )
        }

        val oppdatertOppgaveDto =
            oppgave.copy(
                id = oppgave.id,
                versjon = versjon ?: oppgave.versjon,
                tilordnetRessurs = saksbehandler ?: "",
                beskrivelse = lagOppgaveBeskrivelseFordeling(oppgave = oppgave, nySaksbehandlerIdent = saksbehandler),
                endretAvEnhetsnr = endretAvEnhetsnr ?: oppgave.endretAvEnhetsnr,
            )
        return oppgaveClient.oppdaterOppgave(oppdatertOppgaveDto)
    }

    private fun lagOppgaveBeskrivelseFordeling(
        oppgave: Oppgave,
        nySaksbehandlerIdent: String? = null,
    ): String {
        val innloggetSaksbehandlerIdent = SikkerhetsContext.hentSaksbehandlerEllerSystembruker()
        val saksbehandlerNavn = SikkerhetsContext.hentSaksbehandlerNavn(strict = false)

        val formatertDato = LocalDateTime.now().format(DatoFormat.GOSYS_DATE_TIME)

        val prefix = "--- $formatertDato $saksbehandlerNavn ($innloggetSaksbehandlerIdent) ---\n"
        val endring =
            "Oppgave er flyttet fra ${oppgave.tilordnetRessurs ?: "<ingen>"} til ${nySaksbehandlerIdent ?: "<ingen>"}"

        val nåværendeBeskrivelse =
            if (oppgave.beskrivelse != null) {
                "\n\n${oppgave.beskrivelse}"
            } else {
                ""
            }

        return prefix + endring + nåværendeBeskrivelse
    }

    fun opprettOppgave(request: OpprettOppgaveRequest): Long {
        val oppgave =
            OpprettOppgaveRequestDto(
                personident = request.personident?.ident,
                journalpostId = request.journalpostId,
                prioritet = request.prioritet,
                tema = request.tema,
                tildeltEnhetsnr = request.enhetsnummer,
                behandlingstema = request.behandlingstema,
                fristFerdigstillelse = request.fristFerdigstillelse.format(DateTimeFormatter.ISO_DATE),
                aktivDato = request.aktivDato.format(DateTimeFormatter.ISO_DATE),
                oppgavetype = request.oppgavetype.value,
                beskrivelse = request.beskrivelse,
                behandlingstype = request.behandlingstype,
                tilordnetRessurs = request.tilordnetRessurs?.let { validerNavIdent(it) },
                behandlesAvApplikasjon = request.behandlesAvApplikasjon,
                mappeId = request.mappeId,
            )

        return oppgaveClient.opprettOppgave(oppgave)
    }

    private fun validerNavIdent(id: String): String {
        val lengdeNavIdent = 7

        if (id.length == lengdeNavIdent) {
            return id
        }

        error("Ident=$id er ugyldig")
    }

    fun ferdigstill(
        oppgaveId: Long,
        versjon: Int?,
        endretAvEnhetsnr: String?,
    ) {
        val oppgave = oppgaveClient.finnOppgaveMedId(oppgaveId)

        validerVersjon(versjon, oppgave)

        when (oppgave.status) {
            StatusEnum.OPPRETTET, StatusEnum.AAPNET, StatusEnum.UNDER_BEHANDLING -> {
                val patchOppgaveDto =
                    oppgave.copy(
                        id = oppgave.id,
                        versjon = versjon ?: oppgave.versjon,
                        status = StatusEnum.FERDIGSTILT,
                        endretAvEnhetsnr = endretAvEnhetsnr ?: oppgave.endretAvEnhetsnr,
                    )
                oppgaveClient.oppdaterOppgave(patchOppgaveDto)
            }

            StatusEnum.FERDIGSTILT -> logger.info("Oppgave er allerede ferdigstilt. oppgaveId=$oppgaveId")
            StatusEnum.FEILREGISTRERT -> throw OppslagException(
                "Oppgave har status feilregistrert og kan ikke oppdateres. " +
                    "oppgaveId=$oppgaveId",
                "Oppgave.ferdigstill",
                Level.MEDIUM,
                HttpStatus.BAD_REQUEST,
            )

            null -> throw OppslagException(
                "Oppgave har ingen status og kan ikke oppdateres. " +
                    "oppgaveId=$oppgaveId",
                "Oppgave.ferdigstill",
                Level.MEDIUM,
                HttpStatus.BAD_REQUEST,
            )
        }
    }

    private fun validerVersjon(
        versjon: Int?,
        oppgave: Oppgave,
    ) {
        if (versjon != null && versjon != oppgave.versjon) {
            throw OppslagException(
                "Oppgave har har feil versjon og kan ikke ferdigstilles. " +
                    "oppgaveId=${oppgave.id}",
                "Oppgave.ferdigstill",
                Level.LAV,
                HttpStatus.CONFLICT,
            )
        }
    }

    fun finnMappe(
        enhet: String,
        oppgaveMappe: OppgaveMappe,
    ) = finnMapper(enhet)
        .let { alleMapper ->
            val aktuelleMapper =
                alleMapper.filter { mappe ->
                    oppgaveMappe.navn.any { mappe.navn.endsWith(it, ignoreCase = true) }
                }
            if (aktuelleMapper.size != 1) {
                secureLogger.error("Finner ${aktuelleMapper.size} mapper for enhet=$enhet navn=$oppgaveMappe - mapper=$alleMapper")
                error("Finner ikke mapper for enhet=$enhet navn=$oppgaveMappe. Se secure logs for mer info")
            }
            aktuelleMapper.single()
        }

    fun finnMapper(finnMappeRequest: FinnMappeRequest): FinnMappeResponseDto =
        cacheManager.getValue("oppgave-mappe", finnMappeRequest.enhetsnr) {
            logger.info("Henter mapper på nytt")
            val mappeRespons =
                oppgaveClient
                    .finnMapper(finnMappeRequest)
                    .mapperUtenTema()
            if (mappeRespons.antallTreffTotalt > mappeRespons.mapper.size) {
                logger.error(
                    "Det finnes flere mapper (${mappeRespons.antallTreffTotalt}) " +
                        "enn vi har hentet ut (${mappeRespons.mapper.size}). Sjekk limit. ",
                )
            }
            mappeRespons
        }

    fun finnMapper(enhetNr: String): List<MappeDto> {
        val finnMappeRequest = FinnMappeRequest(enhetsnr = enhetNr, limit = 1000)
        return finnMapper(finnMappeRequest).mapper
    }

    fun oppdaterBehandlingstype(
        oppgaveId: Long,
        versjon: Int,
        behandlingstype: String?,
        endretAvEnhetsnr: String?,
    ): Oppgave =
        oppgaveClient.oppdaterOppgave(
            OppgaveOppdaterBehandlingstype(
                id = oppgaveId,
                versjon = versjon,
                endretAvEnhetsnr = endretAvEnhetsnr,
                behandlingstype = behandlingstype,
            ),
        )

    fun fjernBehandlesAvApplikasjon(
        oppgaveId: Long,
        versjon: Int,
    ) {
        oppgaveClient.fjernBehandlesAvApplikasjon(OppgaveFjernBehandlesAvApplikasjon(oppgaveId, versjon))
    }

    companion object {
        const val MASKINELL_ENHET = "9999"
    }
}

data class OppgaveFjernBehandlesAvApplikasjon(
    val id: Long,
    val versjon: Int,
    @JsonInclude(JsonInclude.Include.ALWAYS) val behandlesAvApplikasjon: Long? = null,
)

/**
 * Sender kun feltene som skal endres. behandlingstype = null fjerner verdien i Gosys.
 */
data class OppgaveOppdaterBehandlingstype(
    val id: Long,
    val versjon: Int,
    val endretAvEnhetsnr: String?,
    @JsonInclude(JsonInclude.Include.ALWAYS) val behandlingstype: String?,
)

/**
 * Vil filtrere bort mapper med tema siden disse er spesifikke for andre ytelser enn våre (f.eks Pensjon og Bidrag)
 **/
private fun FinnMappeResponseDto.mapperUtenTema(): FinnMappeResponseDto {
    val mapperUtenTema = this.mapper.filter { it.tema.isNullOrBlank() }
    return this.copy(mapper = mapperUtenTema, antallTreffTotalt = mapperUtenTema.size)
}

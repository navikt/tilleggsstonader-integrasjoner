package no.nav.tilleggsstonader.integrasjoner.dokarkiv.metadata

import no.nav.tilleggsstonader.kontrakter.dokarkiv.Dokumenttype
import no.nav.tilleggsstonader.kontrakter.felles.Behandlingstema
import no.nav.tilleggsstonader.kontrakter.felles.Stønadstype
import no.nav.tilleggsstonader.kontrakter.felles.Tema
import no.nav.tilleggsstonader.kontrakter.sak.DokumentBrevkode
import org.springframework.stereotype.Component

@Component
data object ReiseArbeidSøknadMetadata : SøknadMetadata(
    tema = Tema.TSR,
    behandlingstema = Behandlingstema.ReiseArbeid,
    dokumenttype = Dokumenttype.REISE_ARBEID_SØKNAD,
    tittel = "Søknad om ${Stønadstype.REISE_ARBEID.visningsnavn}",
    brevkode = DokumentBrevkode.REISE_FOR_Å_KOMME_I_ARBEID.verdi,
)

@Component
data object ReiseArbeidSøknadVedleggMetadata : SøknadVedleggMetadata(
    tema = Tema.TSR,
    dokumenttype = Dokumenttype.REISE_ARBEID_SØKNAD_VEDLEGG,
)

@Component
data object ReiseArbeidFrittståendeBrevMetadata : FrittståendeBrevMetadata(
    tema = Tema.TSR,
    behandlingstema = Behandlingstema.ReiseArbeid,
    dokumenttype = Dokumenttype.REISE_ARBEID_FRITTSTÅENDE_BREV,
)

@Component
data object ReiseArbeidInterntVedtakMetadata : InterntVedtakBrevMetadata(
    tema = Tema.TSR,
    behandlingstema = Behandlingstema.ReiseArbeid,
    dokumenttype = Dokumenttype.REISE_ARBEID_INTERNT_VEDTAK,
    tittel = "Internt vedtak om reise for å komme i arbeid",
)

@Component
data object ReiseArbeidVedtaksbrevMetadata : VedtaksbrevMetadata(
    tema = Tema.TSR,
    behandlingstema = Behandlingstema.ReiseArbeid,
    dokumenttype = Dokumenttype.REISE_ARBEID_VEDTAKSBREV,
)

@Component
data object ReiseArbeidKlageInterntVedtak : KlageInterntVedtak(
    tema = Tema.TSR,
    behandlingstema = Behandlingstema.ReiseArbeid,
    dokumenttype = Dokumenttype.REISE_ARBEID_KLAGE_INTERNT_VEDTAK,
)

@Component
data object ReiseArbeidKlageVedtak : KlageVedtak(
    tema = Tema.TSR,
    behandlingstema = Behandlingstema.ReiseArbeid,
    dokumenttype = Dokumenttype.REISE_ARBEID_KLAGE_VEDTAKSBREV,
)

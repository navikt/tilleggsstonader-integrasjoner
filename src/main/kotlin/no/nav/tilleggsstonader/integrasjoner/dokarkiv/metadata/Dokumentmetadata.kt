package no.nav.tilleggsstonader.integrasjoner.dokarkiv.metadata

import no.nav.tilleggsstonader.integrasjoner.dokarkiv.client.domene.JournalpostType
import no.nav.tilleggsstonader.kontrakter.dokarkiv.Dokumenttype
import no.nav.tilleggsstonader.kontrakter.felles.Behandlingstema
import no.nav.tilleggsstonader.kontrakter.felles.Tema

sealed interface Dokumentmetadata {
    val journalpostType: JournalpostType
    val tema: Tema
    val behandlingstema: Behandlingstema?
    val kanal: String?
    val dokumenttype: Dokumenttype
    val tittel: String?
    val brevkode: String? // NB: Maks lengde som er støttet i joark er 50 tegn
    val dokumentKategori: Dokumentkategori
}

enum class Dokumentkategori(
    private val beskrivelse: String,
) {
    B("Brev"),
    VB("Vedtaksbrev"),
    IB("Infobrev"),
    ES("Elektronisk skjema"),
    TS("Tolkbart skjema"),
    IS("Ikke tolkbart skjema"),
    KS("Konverterte data fra system"),
    KD("Konvertert fra elektronisk arkiv"),
    SED("SED"),
    PUBL_BLANKETT_EOS("Pb EØS"),
    ELEKTRONISK_DIALOG("Elektronisk dialog"),
    REFERAT("Referat"),
    FORVALTNINGSNOTAT("Forvaltningsnotat"), // DENNE BLIR SYNLIG TIL SLUTTBRUKER!
    SOK("Søknad"),
    KA("Klage eller anke"),
}

fun Dokumenttype.tilMetadata(): Dokumentmetadata =
    when (this) {
        Dokumenttype.BARNETILSYN_SØKNAD -> BarnetilsynSøknadMetadata
        Dokumenttype.BARNETILSYN_SØKNAD_VEDLEGG -> BarnetilsynSøknadVedleggMetadata
        Dokumenttype.BARNETILSYN_VEDTAKSBREV -> BarnetilsynVedtaksbrevMetadata
        Dokumenttype.BARNETILSYN_FRITTSTÅENDE_BREV -> BarnetilsynFrittståendeBrevMetadata
        Dokumenttype.BARNETILSYN_INTERNT_VEDTAK -> BarnetilsynInterntVedtakMetadata
        Dokumenttype.BARNETILSYN_KLAGE_VEDTAKSBREV -> BarnetilsynKlageVedtak
        Dokumenttype.BARNETILSYN_KLAGE_INTERNT_VEDTAK -> BarnetilsynKlageInterntVedtak

        Dokumenttype.LÆREMIDLER_SØKNAD -> LæremidlerSøknadMetadata
        Dokumenttype.LÆREMIDLER_SØKNAD_VEDLEGG -> LæremidlerSøknadVedleggMetadata
        Dokumenttype.LÆREMIDLER_VEDTAKSBREV -> LæremidlerVedtaksbrevMetadata
        Dokumenttype.LÆREMIDLER_FRITTSTÅENDE_BREV -> LæremidlerFrittståendeBrevMetadata
        Dokumenttype.LÆREMIDLER_INTERNT_VEDTAK -> LæremidlerInterntVedtakMetadata
        Dokumenttype.LÆREMIDLER_KLAGE_VEDTAKSBREV -> LæremidlerKlageVedtak
        Dokumenttype.LÆREMIDLER_KLAGE_INTERNT_VEDTAK -> LæremidlerKlageInterntVedtak

        Dokumenttype.BOUTGIFTER_VEDTAKSBREV -> BoutgifterVedtaksbrevMetadata
        Dokumenttype.BOUTGIFTER_FRITTSTÅENDE_BREV -> BoutgifterFrittståendeBrevMetadata
        Dokumenttype.BOUTGIFTER_INTERNT_VEDTAK -> BoutgifterInterntVedtakMetadata
        Dokumenttype.BOUTGIFTER_KLAGE_VEDTAKSBREV -> BoutgifterKlageVedtak
        Dokumenttype.BOUTGIFTER_KLAGE_INTERNT_VEDTAK -> BoutgifterKlageInterntVedtak

        Dokumenttype.DAGLIG_REISE_TSO_VEDTAKSBREV -> DagligReiseTsoVedtaksbrevMetadata
        Dokumenttype.DAGLIG_REISE_TSO_FRITTSTÅENDE_BREV -> DagligReiseTsoFrittståendeBrevMetadata
        Dokumenttype.DAGLIG_REISE_TSO_INTERNT_VEDTAK -> DagligReiseTsoInterntVedtakMetadata
        Dokumenttype.DAGLIG_REISE_TSO_KLAGE_VEDTAKSBREV -> DagligReiseTsoKlageVedtak
        Dokumenttype.DAGLIG_REISE_TSO_KLAGE_INTERNT_VEDTAK -> DagligReiseTsoKlageInterntVedtak
        Dokumenttype.DAGLIG_REISE_TSO_KJØRELISTE -> DagligReiseTsoKjørelisteMetadata
        Dokumenttype.DAGLIG_REISE_TSO_KJØRELISTE_VEDLEGG -> DagligReiseTsoKjørelisteVedleggMetadata

        Dokumenttype.DAGLIG_REISE_TSR_VEDTAKSBREV -> DagligReiseTsrVedtaksbrevMetadata
        Dokumenttype.DAGLIG_REISE_TSR_FRITTSTÅENDE_BREV -> DagligReiseTsrFrittståendeBrevMetadata
        Dokumenttype.DAGLIG_REISE_TSR_INTERNT_VEDTAK -> DagligReiseTsrInterntVedtakMetadata
        Dokumenttype.DAGLIG_REISE_TSR_KLAGE_VEDTAKSBREV -> DagligReiseTsrKlageVedtak
        Dokumenttype.DAGLIG_REISE_TSR_KLAGE_INTERNT_VEDTAK -> DagligReiseTsrKlageInterntVedtak
        Dokumenttype.DAGLIG_REISE_TSR_KJØRELISTE -> DagligReiseTsrKjørelisteMetadata
        Dokumenttype.DAGLIG_REISE_TSR_KJØRELISTE_VEDLEGG -> DagligReiseTsrKjørelisteVedlegg

        // Setter tema TSO som default, så er det opp til Sak å eventuelt endre dette før journalposten ferdigstilles.
        Dokumenttype.REISE_TIL_SAMLING_TSO_SØKNAD -> ReiseTilSamlingTsoSøknadMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSO_SØKNAD_VEDLEGG -> ReiseTilSamlingTsoSøknadVedleggMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSO_VEDTAKSBREV -> ReiseTilSamlingTsoVedtaksbrevMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSO_FRITTSTÅENDE_BREV -> ReiseTilSamlingTsoFrittståendeBrevMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSO_INTERNT_VEDTAK -> ReiseTilSamlingTsoInterntVedtakMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSO_KLAGE_VEDTAKSBREV -> ReiseTilSamlingTsoKlageVedtak
        Dokumenttype.REISE_TIL_SAMLING_TSO_KLAGE_INTERNT_VEDTAK -> ReiseTilSamlingTsoKlageInterntVedtak

        Dokumenttype.REISE_TIL_SAMLING_TSR_SØKNAD -> ReiseTilSamlingTsrSøknadMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSR_SØKNAD_VEDLEGG -> ReiseTilSamlingTsrSøknadVedleggMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSR_VEDTAKSBREV -> ReiseTilSamlingTsrVedtaksbrevMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSR_FRITTSTÅENDE_BREV -> ReiseTilSamlingTsrFrittståendeBrevMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSR_INTERNT_VEDTAK -> ReiseTilSamlingTsrInterntVedtakMetadata
        Dokumenttype.REISE_TIL_SAMLING_TSR_KLAGE_VEDTAKSBREV -> ReiseTilSamlingTsrKlageVedtak
        Dokumenttype.REISE_TIL_SAMLING_TSR_KLAGE_INTERNT_VEDTAK -> ReiseTilSamlingTsrKlageInterntVedtak

        Dokumenttype.FLYTTING_TSO_SØKNAD -> FlyttingTsoSøknadMetadata
        Dokumenttype.FLYTTING_TSO_SØKNAD_VEDLEGG -> FlyttingTsoSøknadVedleggMetadata
        Dokumenttype.FLYTTING_TSO_VEDTAKSBREV -> FlyttingTsoVedtaksbrevMetadata
        Dokumenttype.FLYTTING_TSO_FRITTSTÅENDE_BREV -> FlyttingTsoFrittståendeBrevMetadata
        Dokumenttype.FLYTTING_TSO_INTERNT_VEDTAK -> FlyttingTsoInterntVedtakMetadata
        Dokumenttype.FLYTTING_TSO_KLAGE_VEDTAKSBREV -> FlyttingTsoKlageVedtak
        Dokumenttype.FLYTTING_TSO_KLAGE_INTERNT_VEDTAK -> FlyttingTsoKlageInterntVedtak

        Dokumenttype.FLYTTING_TSR_SØKNAD -> FlyttingTsrSøknadMetadata
        Dokumenttype.FLYTTING_TSR_SØKNAD_VEDLEGG -> FlyttingTsrSøknadVedleggMetadata
        Dokumenttype.FLYTTING_TSR_VEDTAKSBREV -> FlyttingTsrVedtaksbrevMetadata
        Dokumenttype.FLYTTING_TSR_FRITTSTÅENDE_BREV -> FlyttingTsrFrittståendeBrevMetadata
        Dokumenttype.FLYTTING_TSR_INTERNT_VEDTAK -> FlyttingTsrInterntVedtakMetadata
        Dokumenttype.FLYTTING_TSR_KLAGE_VEDTAKSBREV -> FlyttingTsrKlageVedtak
        Dokumenttype.FLYTTING_TSR_KLAGE_INTERNT_VEDTAK -> FlyttingTsrKlageInterntVedtak

        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_SØKNAD ->
            ReiseOppstartAvslutningHjemreiseTsoSøknadMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_SØKNAD_VEDLEGG ->
            ReiseOppstartAvslutningHjemreiseTsoSøknadVedleggMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_VEDTAKSBREV ->
            ReiseOppstartAvslutningHjemreiseTsoVedtaksbrevMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_FRITTSTÅENDE_BREV ->
            ReiseOppstartAvslutningHjemreiseTsoFrittståendeBrevMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_INTERNT_VEDTAK ->
            ReiseOppstartAvslutningHjemreiseTsoInterntVedtakMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_KLAGE_VEDTAKSBREV ->
            ReiseOppstartAvslutningHjemreiseTsoKlageVedtak
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSO_KLAGE_INTERNT_VEDTAK ->
            ReiseOppstartAvslutningHjemreiseTsoKlageInterntVedtak

        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_SØKNAD ->
            ReiseOppstartAvslutningHjemreiseTsrSøknadMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_SØKNAD_VEDLEGG ->
            ReiseOppstartAvslutningHjemreiseTsrSøknadVedleggMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_VEDTAKSBREV ->
            ReiseOppstartAvslutningHjemreiseTsrVedtaksbrevMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_FRITTSTÅENDE_BREV ->
            ReiseOppstartAvslutningHjemreiseTsrFrittståendeBrevMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_INTERNT_VEDTAK ->
            ReiseOppstartAvslutningHjemreiseTsrInterntVedtakMetadata
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_KLAGE_VEDTAKSBREV ->
            ReiseOppstartAvslutningHjemreiseTsrKlageVedtak
        Dokumenttype.REISE_OPPSTART_AVSLUTNING_HJEMREISE_TSR_KLAGE_INTERNT_VEDTAK ->
            ReiseOppstartAvslutningHjemreiseTsrKlageInterntVedtak

        Dokumenttype.REISE_ARBEID_SØKNAD -> ReiseArbeidSøknadMetadata
        Dokumenttype.REISE_ARBEID_SØKNAD_VEDLEGG -> ReiseArbeidSøknadVedleggMetadata
        Dokumenttype.REISE_ARBEID_VEDTAKSBREV -> ReiseArbeidVedtaksbrevMetadata
        Dokumenttype.REISE_ARBEID_FRITTSTÅENDE_BREV -> ReiseArbeidFrittståendeBrevMetadata
        Dokumenttype.REISE_ARBEID_INTERNT_VEDTAK -> ReiseArbeidInterntVedtakMetadata
        Dokumenttype.REISE_ARBEID_KLAGE_VEDTAKSBREV -> ReiseArbeidKlageVedtak
        Dokumenttype.REISE_ARBEID_KLAGE_INTERNT_VEDTAK -> ReiseArbeidKlageInterntVedtak
    }

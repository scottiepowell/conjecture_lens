package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.conjecturelens.WireJson.*;

final class CitationGroundingTest {
    private static final Path IO_JSON = Path.of("fixtures/task0013/sources/01-io-competing-explanations/labeled.json");
    private static final Path IO_PROSE = Path.of("fixtures/task0013/sources/01-io-competing-explanations/prose.txt");

    @Test void canonicalViewsPreserveTask0013TextOrderAndMapping() throws Exception {
        String labeled = Files.readString(IO_JSON);
        var views = CitationGrounding.canonicalViews(labeled);
        var source = CitationGrounding.source((String) views.get("json"), "json");
        assertEquals(ListOf.ids("p1", "p2", "p3"), source.ids());
        assertEquals("The data suggests two possible explanations. First, heat could be rising steadily through a conductive crust. While this background heat flow — measured at 1 to 3 watts per square meter — is relatively gentle on a local scale (roughly equivalent to a small nightlight glowing under every square yard), across the entire moon it represents a release of energy up to 30 times Earth’s average.", source.textById().get("p2"));
        assertTrue(((String) views.get("prose")).startsWith("[p1] "));
        assertFalse(((String) views.get("prose")).contains("reviewer"));
        assertEquals(Files.readString(IO_PROSE).replace("\n", " ").replaceAll("\\s+", " ").trim(),
            source.textById().values().stream().reduce((a, b) -> a + " " + b).orElse("").replaceAll("\\s+", " ").trim());
    }

    @Test void auditFlagsUnknownAndUncitedClaimsWithoutRepairing() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Observed fact.\"},{\"id\":\"p2\",\"text\":\"Qualification.\"}]}";
        var valid = CitationGrounding.audit(source, "json", "Observed fact [p1]. Qualification [p2].");
        assertEquals(true, valid.get("valid"));
        assertEquals(ListOf.ids("p1", "p2"), valid.get("citedIds"));
        var invented = CitationGrounding.audit(source, "json", "Observed fact [1].");
        assertEquals(false, invented.get("valid"));
        assertEquals(ListOf.ids("1"), invented.get("unknownIds"));
        var prefixed = CitationGrounding.audit(source, "json", "Observed fact [ID: 1].");
        assertEquals(ListOf.ids("1"), prefixed.get("unknownIds"));
        var uncited = CitationGrounding.audit(source, "json", "Observed fact [p1]. Qualification omitted.");
        assertEquals(false, uncited.get("valid"));
        assertEquals(1, ((java.util.List<?>) uncited.get("uncitedClaims")).size());
    }

    @Test void noIdInputDoesNotRequireOrInventCitationsAndWrongClaimSeparatesSupport() {
        String noIds = "A source paragraph without an assigned label.";
        var plain = CitationGrounding.audit(noIds, "prose", "A summary without a citation.");
        assertEquals(false, plain.get("idsSupplied"));
        assertEquals(true, plain.get("valid"));
        assertEquals(List.of(), plain.get("uncitedClaims"));
        var invented = CitationGrounding.audit(noIds, "prose", "A summary [1].");
        assertEquals(false, invented.get("valid"));
        var wrong = CitationGrounding.audit("{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Observed fact.\"}]}", "json", "A different claim [p1].");
        assertEquals(true, wrong.get("citationValidity"));
        assertEquals("unverified; ID validity does not establish semantic support", wrong.get("claimSupport"));
    }

    @Test void bareMalformedAndSemanticallyWrongCitationsAreDistinct() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Cats are mammals.\"},{\"id\":\"p2\",\"text\":\"Dogs bark.\"}]}";
        var bare = CitationGrounding.audit(source, "json", "Cats are mammals, p1.");
        assertEquals(List.of("p1"), bare.get("bareIds"));
        var malformed = CitationGrounding.audit(source, "json", "Cats are mammals [p1 extra].");
        assertEquals(List.of("p1 extra"), malformed.get("malformedCitations"));
        var wrong = CitationGrounding.audit(source, "json", "Cats bark [p2].");
        assertEquals(List.of("p2"), wrong.get("citedIds"));
        assertEquals("unverified; ID validity does not establish semantic support", wrong.get("claimSupport"));
    }

    @Test void trailingCitationAfterSentencePunctuationStaysWithItsClaim() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Magnitude is size.\"},{\"id\":\"p2\",\"text\":\"Intensity is shaking.\"},{\"id\":\"p3\",\"text\":\"One event can have many intensities.\"}]}";
        String response = "- Magnitude describes size. [p1]\n- Intensity describes shaking. [p2]\n- One event can have many intensities. [p3]";
        var audit = CitationGrounding.audit(source, "json", response);
        assertEquals(List.of("p1", "p2", "p3"), audit.get("citedIds"));
        assertEquals(List.of(), audit.get("uncitedClaims"));
        assertTrue((Boolean) audit.get("valid"));
    }

    @Test void sameLineTrailingCitationsAttachToTheImmediatelyPrecedingClaims() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Claim one.\"},{\"id\":\"p2\",\"text\":\"Claim two.\"}]}";
        var attachments = CitationGrounding.claimAttachments("Claim one. [p1] Claim two. [p2]");
        assertEquals(List.of("Claim one [p1].", "Claim two [p2]."),
            attachments.stream().map(CitationGrounding.ClaimAttachment::claim).toList());
        assertEquals(List.of(List.of("p1"), List.of("p2")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        var audit = CitationGrounding.audit(source, "json", "Claim one. [p1] Claim two. [p2]");
        assertEquals(List.of(), audit.get("uncitedClaims"));
        assertTrue((Boolean) audit.get("valid"));
    }

    @Test void sameLineCitationCannotAlsoSatisfyTheFollowingClaim() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Claim one.\"},{\"id\":\"p2\",\"text\":\"Claim two.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "Claim one. [p1] Claim two.");
        assertEquals(List.of("Claim two."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void sameLineTrailingCitationGroupStaysWithThePrecedingClaim() {
        var attachments = CitationGrounding.claimAttachments("Claim one. [p1] [p2] Claim two.");
        assertEquals(List.of(List.of("p1", "p2")),
            attachments.stream().filter(a -> !a.ids().isEmpty()).map(CitationGrounding.ClaimAttachment::ids).toList());
        assertEquals(List.of("Claim two."), attachments.stream().filter(a -> a.ids().isEmpty())
            .map(CitationGrounding.ClaimAttachment::claim).toList());
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First fact.\"},{\"id\":\"p2\",\"text\":\"Second fact.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "Claim one. [p1] [p2] Claim two.");
        assertEquals(List.of("Claim two."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void groupedTrailingCitationsSupportAdjacentBracketsAndFollowingClaim() {
        var attachments = CitationGrounding.claimAttachments("Claim one. [p1][p2] Claim two. [p3]");
        assertEquals(List.of(List.of("p1", "p2"), List.of("p3")),
            attachments.stream().filter(a -> !a.ids().isEmpty()).map(CitationGrounding.ClaimAttachment::ids).toList());
        assertEquals(List.of("Claim one [p1][p2].", "Claim two [p3]."),
            attachments.stream().map(CitationGrounding.ClaimAttachment::claim).toList());
    }

    @Test void citationGroupDoesNotCrossCrLfOrVerticalWhitespace() {
        for (String boundary : List.of("\r\n", String.valueOf((char) 0x0B), "\f")) {
            var attachments = CitationGrounding.claimAttachments("Claim one. [p1]" + boundary + "[p2] Claim two.");
            assertEquals(List.of("p1"), attachments.get(0).ids(), boundary.codePoints().boxed().toList().toString());
            assertFalse(attachments.get(1).ids().contains("p1"));
            assertFalse(attachments.get(0).ids().contains("p2"));
        }
    }

    @Test void lineBreakCitationDoesNotContinueThePreviousGroupOrCiteTheNextClaim() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First fact.\"},{\"id\":\"p2\",\"text\":\"Second fact.\"}]}";
        for (String boundary : List.of("\n", "\r\n", String.valueOf((char) 0x0B), "\f")) {
            String response = "Claim one. [p1]" + boundary + "[p2] Claim two.";
            var attachments = CitationGrounding.claimAttachments(response);
            assertEquals(List.of(List.of("p1"), List.of()),
                attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList(),
                boundary.codePoints().boxed().toList().toString());
            var audit = CitationGrounding.audit(source, "json", response);
            assertEquals(List.of("Claim two."), audit.get("uncitedClaims"));
            assertFalse((Boolean) audit.get("valid"));
        }
    }

    @Test void anUnrelatedLeadingCitationStillRemainsAnIntentionalContext() {
        var attachments = CitationGrounding.claimAttachments("[p2] Claim two.");
        assertEquals(List.of(List.of("p2")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
    }

    @Test void intermediateLineBreakContinuationIsNotAssignedToTheNextClaim() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First fact.\"},{\"id\":\"p2\",\"text\":\"Second fact.\"},{\"id\":\"p3\",\"text\":\"Third fact.\"}]}";
        String response = "Claim one. [p1]\n[p2] Claim two. Claim three. [p3]";
        var attachments = CitationGrounding.claimAttachments(response);
        assertEquals(List.of(List.of("p1"), List.of(), List.of("p3")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        var audit = CitationGrounding.audit(source, "json", response);
        assertEquals(List.of("Claim two."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void aLineBreakAfterOneClaimDoesNotSuppressTheNextClaimsOwnCitation() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First fact.\"},{\"id\":\"p2\",\"text\":\"Second fact.\"}]}";
        String response = "Claim one. [p1]\nClaim two. [p2]";
        var attachments = CitationGrounding.claimAttachments(response);
        assertEquals(List.of(List.of("p1"), List.of("p2")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        assertTrue((Boolean) CitationGrounding.audit(source, "json", response).get("valid"));
    }

    @Test void explicitBulletMarkerPreservesLeadingCitationOnDistinctBullet() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First fact.\"},{\"id\":\"p2\",\"text\":\"Second fact.\"}]}";
        for (String marker : List.of("-", "*", "•")) {
            String response = marker + " Claim one [p1].\n" + marker + " [p2] Claim two.";
            var attachments = CitationGrounding.claimAttachments(response);
            assertEquals(List.of(List.of("p1"), List.of("p2")),
                attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList(), marker);
            assertTrue((Boolean) CitationGrounding.audit(source, "json", response).get("valid"), marker);
        }
    }

    @Test void plainWrappedContinuationStillSuppressesTheAmbiguousLeadingCitation() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First fact.\"},{\"id\":\"p2\",\"text\":\"Second fact.\"},{\"id\":\"p3\",\"text\":\"Third fact.\"}]}";
        String response = "Claim one. [p1]\n[p2] Claim two. Claim three. [p3]";
        var audit = CitationGrounding.audit(source, "json", response);
        assertEquals(List.of("Claim two."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void midSentenceUsAbbreviationStaysInsideTheCitedClaim() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers U.S. temperature.\"}]}";
        var attachments = CitationGrounding.claimAttachments("The report covers U.S. temperature [p1].");
        assertEquals(List.of(List.of("p1")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        assertTrue((Boolean) CitationGrounding.audit(source, "json", "The report covers U.S. temperature [p1].").get("valid"));
    }

    @Test void UsEndingASentenceStillSplitsBeforeTheNextUncitedClaim() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers the U.S.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "The report covers the U.S. [p1]. It continues without a citation.");
        assertEquals(List.of("It continues without a citation."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void UsAbbreviationDoesNotBorrowCitationAcrossLineOrBulletBoundaries() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers U.S.\"},{\"id\":\"p2\",\"text\":\"The next item.\"}]}";
        var attachments = CitationGrounding.claimAttachments("The report covers U.S.\n- The next item [p2].");
        assertEquals(List.of(List.of(), List.of("p2")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
    }

    @Test void UsAbbreviationOnlySuppressesBoundaryForLowercaseContinuation() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers U.S. temperature.\"}]}";
        var attachments = CitationGrounding.claimAttachments("The report covers U.S. temperature [p1].");
        assertEquals(List.of(List.of("p1")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        assertTrue((Boolean) CitationGrounding.audit(source, "json", "The report covers U.S. temperature [p1].").get("valid"));
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "  ", " \t "})
    void UsAbbreviationConsumesCompleteWhitespaceBeforeLowercaseContinuation(String separator) {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers U.S. temperature.\"}]}";
        String response = "The report covers U.S." + separator + "temperature [p1].";
        var attachments = CitationGrounding.claimAttachments(response);
        assertEquals(List.of(List.of("p1")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        assertTrue((Boolean) CitationGrounding.audit(source, "json", response).get("valid"));
    }

    @Test void UsAbbreviationStillSplitsBeforeNonLowercaseAfterMultipleSpaces() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers the U.S.\"},{\"id\":\"p2\",\"text\":\"Temperatures rose.\"}]}";
        for (String response : List.of(
                "The report covers the U.S.  \u201cTemperatures rose\u201d [p2].",
                "The report covers the U.S.  2027 outlook [p2].",
                "The report covers the U.S.  Temperatures rose [p2].")) {
            var attachments = CitationGrounding.claimAttachments(response);
            assertEquals(List.of(List.of(), List.of("p2")),
                attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList(), response);
            assertEquals(List.of("The report covers the U.S."),
                CitationGrounding.audit(source, "json", response).get("uncitedClaims"), response);
        }
    }

    @Test void UsAbbreviationBeforeQuotedSentenceDoesNotBorrowFollowingCitation() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers the U.S.\"},{\"id\":\"p2\",\"text\":\"Temperatures rose.\"}]}";
        String response = "The report covers the U.S. “Temperatures rose” [p2].";
        var attachments = CitationGrounding.claimAttachments(response);
        assertEquals(List.of(List.of(), List.of("p2")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        var audit = CitationGrounding.audit(source, "json", response);
        assertEquals(List.of("The report covers the U.S."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void UsAbbreviationBeforeNumericSentenceDoesNotBorrowFollowingCitation() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"The report covers the U.S.\"},{\"id\":\"p2\",\"text\":\"2027 outlook.\"}]}";
        String response = "The report covers the U.S. 2027 outlook [p2].";
        var attachments = CitationGrounding.claimAttachments(response);
        assertEquals(List.of(List.of(), List.of("p2")),
            attachments.stream().map(CitationGrounding.ClaimAttachment::ids).toList());
        var audit = CitationGrounding.audit(source, "json", response);
        assertEquals(List.of("The report covers the U.S."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void trailingCitationCannotBleedAcrossLineBoundary() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"},{\"id\":\"p2\",\"text\":\"Second.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "First. [p1]\nSecond without a citation.");
        assertEquals(List.of("Second without a citation."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void detachedCitationCannotSatisfyClaimsAcrossVerticalWhitespace() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"}]}";
        for (String boundary : List.of(String.valueOf((char) 0x0B), "\f")) {
            var audit = CitationGrounding.audit(source, "json", "First." + boundary + "[p1]" + boundary + "Second.");
            assertEquals(List.of("First.", "Second."), audit.get("uncitedClaims"));
            assertFalse((Boolean) audit.get("valid"));
        }
    }

    @Test void verticalWhitespaceAtBoundaryIsNotSameLineCitation() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "First." + ((char) 0x0B) + "[p1]" + ((char) 0x0B));
        assertEquals(List.of("First."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void detachedCitationOnNextLineDoesNotSatisfyEitherClaimLf() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"},{\"id\":\"p2\",\"text\":\"Second.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "First.\n\n[p1]\nSecond.");
        assertEquals(List.of("First.", "Second."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void detachedCitationOnNextLineDoesNotSatisfyEitherClaimCrLf() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"},{\"id\":\"p2\",\"text\":\"Second.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "First.\r\n\r\n[p1]\r\nSecond.");
        assertEquals(List.of("First.", "Second."), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void allJavaLineSeparatorsKeepDetachedCitationDetached() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"}]}";
        for (String boundary : List.of("\n", "\r\n", "\r", "\u0085", "\u2028", "\u2029")) {
            var audit = CitationGrounding.audit(source, "json", "First." + boundary + "[p1]" + boundary + "Second.");
            assertEquals(List.of("First.", "Second."), audit.get("uncitedClaims"), boundary.codePoints().boxed().toList().toString());
            assertFalse((Boolean) audit.get("valid"));
        }
    }

    @Test void unknownTrailingCitationRemainsUnknown() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"First.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "First. [p9]");
        assertEquals(List.of("p9"), audit.get("unknownIds"));
        assertEquals(List.of(), audit.get("uncitedClaims"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void mixedValidAndBareOccurrencesKeepCitationAndBareSignalsSeparate() {
        String source = "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Cats are mammals.\"}]}";
        var audit = CitationGrounding.audit(source, "json", "Cats are mammals [p1], as noted in p1.");
        assertEquals(List.of("p1"), audit.get("citedIds"));
        assertEquals(List.of("p1"), audit.get("bareIds"));
        assertFalse((Boolean) audit.get("valid"));
    }

    @Test void citationAuditRunsThroughTheCliEntryPointWithFakeResponseFiles() throws Exception {
        Path dir = Files.createTempDirectory("citation-cli-");
        Path source = dir.resolve("source.json"), response = dir.resolve("response.txt");
        Files.writeString(source, "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Observed fact.\"}]}");
        Files.writeString(response, "Observed fact [p1].");
        var stdout = new ByteArrayOutputStream();
        int code = Main.run(new String[]{"citation-audit", source.toString(), "json", response.toString()},
            new PrintStream(stdout), new PrintStream(new ByteArrayOutputStream()));
        assertEquals(0, code);
        assertEquals(true, parse(stdout.toString(StandardCharsets.UTF_8)).get("valid").getAsBoolean());
    }

    private static final class ListOf {
        static java.util.List<String> ids(String... ids) { return java.util.List.of(ids); }
    }
}

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import diagnostic.AssetAvailabilityConsistencyDiagnostic;
import model.Asset;
import model.Assignment;
import model.DepreciationReport;
import model.Warranty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetManagementMenuWorkflowTest {

    private final PrintStream originalOut = System.out;
    private final java.io.InputStream originalIn = System.in;

    @AfterEach
    void restoreStandardStreams() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    @Test
    void registersAssetAndRejectsEmptyAndCaseInsensitiveDuplicateTags() {
        String output = runMenu(
                "1\nAST-NEW\nDell Server\nServer\n"
                        + "1\nast-001\nAnother Laptop\nLaptop\n"
                        + "1\n\n\n\n"
                        + "0\n"
        );

        assertContains(output, "Asset registered successfully!");
        assertContains(output, "An asset with this tag already exists: ast-001");
        assertContains(output, "Asset tag, name, and category cannot be empty.");
    }

    @Test
    void createsRequestAndRejectsInvalidEmployeeAndUnavailableAsset() {
        String output = runMenu(
                "2\n1\n101\n"
                        + "2\n999\n"
                        + "2\n2\n0\n"
                        + "3\n1\n1\n202\n"
                        + "2\n1\n303\n"
                        + "0\n"
        );

        assertContains(output, "Asset request submitted successfully!");
        assertContains(output, "Asset not found.");
        assertContains(output, "Employee ID must be greater than zero.");
        assertContains(output, "This asset is not available for requests.");
    }

    @Test
    void approvesRequestCreatesAssignmentAndChangesAssetStatus() {
        String output = runMenu(
                "2\n1\n101\n"
                        + "11\n1\n1\n"
                        + "4\n1\n1\n"
                        + "0\n"
        );

        assertContains(output, "Request approved successfully!");
        assertContains(output, "Request Status: APPROVED");
        assertContains(output, "Current Status: ASSIGNED");
        assertContains(output, "Assignment Status: ACTIVE");
    }

    @Test
    void rejectsRequestAndRemovesItFromPendingRequests() {
        String output = runMenu(
                "2\n1\n101\n"
                        + "11\n1\n2\n"
                        + "11\n"
                        + "0\n"
        );

        assertContains(output, "Request rejected successfully.");
        assertContains(output, "No pending requests to process.");
    }

    @Test
    void rejectsInvalidPendingRequestIdSafely() {
        String output = runMenu(
                "2\n1\n101\n"
                        + "11\n999\n"
                        + "0\n"
        );

        assertContains(output, "Request not found.");
    }

    @Test
    void preventsAssigningAnAlreadyAssignedAsset() {
        String output = runMenu(
                "3\n1\n1\n101\n"
                        + "3\n1\n1\n202\n"
                        + "0\n"
        );

        assertContains(output, "Asset assigned successfully!");
        assertContains(output, "Asset is not available for assignment.");
    }

    @Test
    void rejectsInvalidAssetAndEmployeeIdsForDirectAssignment() {
        String output = runMenu(
                "3\n1\n999\n"
                        + "3\n1\n1\n0\n"
                        + "0\n"
        );

        assertContains(output, "Asset not found.");
        assertContains(output, "Employee ID must be greater than zero.");
    }

    @Test
    void returnsAssignedAssetAndRejectsRepeatedReturn() {
        String output = runMenu(
                "3\n1\n1\n101\n"
                        + "3\n2\n1\n"
                        + "4\n1\n1\n"
                        + "3\n2\n1\n"
                        + "0\n"
        );

        assertContains(output, "Asset returned successfully!");
        assertContains(output, "Current Status: AVAILABLE");
        assertContains(output, "This asset has no active assignment.");
    }

    @Test
    void menuDisplaysAndRunsAssetAvailabilityDiagnostic() {
        String output = runMenu("12\n0\n");

        assertContains(output, "12. Diagnose Asset Availability Consistency");
        assertContains(output, "No asset availability inconsistencies found.");
    }

    @Test
    void menuReportsAssetAvailabilityDiagnosticFailure() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));

        AssetManagementMenu.displayAssetAvailabilityConsistencyDiagnostic(
                new AssetAvailabilityConsistencyDiagnostic(),
                List.of(new Asset(1, "AST-001", "Dell Laptop", "Laptop", null)),
                List.<Assignment>of()
        );

        String diagnosticOutput = output.toString(StandardCharsets.UTF_8);
        assertContains(
                diagnosticOutput,
                "Asset availability diagnostic failed:"
        );
        assertContains(
                diagnosticOutput,
                "Asset status cannot be null for asset 1"
        );
        assertFalse(
                diagnosticOutput.contains(
                        "No asset availability inconsistencies found."
                )
        );
    }

    @Test
    void warrantyExpiryReportPreservesOrderStatusAndDaysAndOmitsUnlinkedAssets() {
        LocalDate today = LocalDate.of(2026, 12, 3);
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-03T00:00:00Z"),
                ZoneOffset.UTC
        );
        List<Warranty> warranties = List.of(
                new Warranty(1, 2, today.plusDays(40), clock),
                new Warranty(2, 99, today.plusDays(5), clock),
                new Warranty(3, 1, today.minusDays(2), clock),
                new Warranty(4, 3, today.plusDays(10), clock)
        );
        Map<Integer, Asset> assetsById = Map.of(
                1, new Asset(1, "AST-001", "Dell Laptop", "Laptop", "Available"),
                2, new Asset(2, "AST-002", "HP Monitor", "Monitor", "Available"),
                3, new Asset(3, "AST-003", "Logitech Keyboard", "Peripheral", "Available")
        );

        String report = AssetManagementMenu.renderWarrantyExpiryReport(
                warranties, assetsById
        );

        String lineSeparator = System.lineSeparator();
        String expected = "\nAsset: HP Monitor" + lineSeparator
                + "Asset ID: 2" + lineSeparator
                + "Expiry Date: " + today.plusDays(40) + lineSeparator
                + "Status: ACTIVE" + lineSeparator
                + "Days remaining: 40" + lineSeparator
                + "\nAsset: Dell Laptop" + lineSeparator
                + "Asset ID: 1" + lineSeparator
                + "Expiry Date: " + today.minusDays(2) + lineSeparator
                + "Status: EXPIRED" + lineSeparator
                + "Expired 2 day(s) ago" + lineSeparator
                + "\nAsset: Logitech Keyboard" + lineSeparator
                + "Asset ID: 3" + lineSeparator
                + "Expiry Date: " + today.plusDays(10) + lineSeparator
                + "Status: EXPIRING SOON" + lineSeparator
                + "Days remaining: 10" + lineSeparator;

        assertEquals(expected, report);
    }

    @Test
    void menuDisplaysWarrantyExpiryReportInRegistrationOrder() {
        LocalDate today = LocalDate.now();
        String output = runMenu(
                "7\n1\n2\n" + today.plusDays(40) + "\n"
                        + "7\n1\n1\n" + today.minusDays(2) + "\n"
                        + "7\n1\n3\n" + today.plusDays(10) + "\n"
                        + "7\n2\n0\n"
                        + "0\n"
        );

        String report = output.substring(
                output.indexOf("--- Warranty Expiry Report ---")
        );
        assertTrue(report.indexOf("Asset: HP Monitor")
                < report.indexOf("Asset: Dell Laptop"));
        assertTrue(report.indexOf("Asset: Dell Laptop")
                < report.indexOf("Asset: Logitech Keyboard"));
        assertContains(report, "Status: ACTIVE");
        assertContains(report, "Status: EXPIRED");
        assertContains(report, "Status: EXPIRING SOON");
        assertContains(report, "Days remaining:");
        assertContains(report, "Expired ");
    }

    @Test
    void depreciationReportOutputRetainsLabelsAndValues() {
        String output = runMenu(
                "8\n1\n50000\n5000\n5\n2\n"
                        + "0\n"
        );

        assertContains(output, "===== DEPRECIATION REPORT =====");
        assertContains(output, "Asset Name: Dell Laptop");
        assertContains(output, "Asset Tag: AST-001");
        assertContains(output, "Method: Straight-Line Method");
        assertContains(output, "Purchase Cost: 50000.00");
        assertContains(output, "Residual Value: 5000.00");
        assertContains(output, "Useful Life: 5 years");
        assertContains(output, "Elapsed Years: 2");
        assertContains(output, "Annual Depreciation: 9000.00");
        assertContains(output, "Accumulated Depreciation: 18000.00");
        assertContains(output, "Current Book Value: 32000.00");

        String expectedReport = String.join(
                System.lineSeparator(),
                "Asset Name: Dell Laptop",
                "Asset Tag: AST-001",
                "Method: Straight-Line Method",
                "Purchase Cost: 50000.00",
                "Residual Value: 5000.00",
                "Useful Life: 5 years",
                "Elapsed Years: 2",
                "Annual Depreciation: 9000.00",
                "Accumulated Depreciation: 18000.00",
                "Current Book Value: 32000.00"
        );
        String renderedReport = AssetManagementMenu.renderDepreciationReport(
                new Asset(1, "AST-001", "Dell Laptop", "Laptop", "AVAILABLE"),
                new DepreciationReport(1, 50_000, 5_000, 5, 2)
        );
        assertEquals(expectedReport, renderedReport);
        assertFalse(renderedReport.endsWith(System.lineSeparator()));
        assertContains(output, expectedReport + System.lineSeparator());
    }

    private String runMenu(String input) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setIn(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)
        ));
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));

        AssetManagementMenu.main(new String[0]);

        return output.toString(StandardCharsets.UTF_8);
    }

    private static void assertContains(String output, String expected) {
        assertTrue(
                output.contains(expected),
                () -> "Expected output to contain: " + expected
                        + "\nActual output:\n" + output
        );
    }
}

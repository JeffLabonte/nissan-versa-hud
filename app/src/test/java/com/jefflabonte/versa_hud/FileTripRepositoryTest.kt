package com.jefflabonte.versa_hud

import android.content.Context
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/**
 * Unit tests for FileTripRepository, focusing on the CSV serialization and file writing logic.
 */
class FileTripRepositoryTest {

    private Context mockContext: Context
    private FileTripRepository repository: FileTripRepository
    private File tempDir: File

    @Before
    fun setup() {
        // Mock Android context to provide a testable environment for getExternalFilesDir
        mockContext = mock(Context::class.java)
        // Use the system's temporary directory as a safe location for testing file operations
        tempDir = createTempDirectory("test_storage").toFile()

        // Mock the context to return our temp directory for external files
        `when`(mockContext.getExternalFilesDir(anyString())).thenReturn(tempDir)

        repository = FileTripRepository(mockContext)
    }

    @After
    fun tearDown() {
        // Clean up the temporary directory and its contents after each test
        if (tempDir != null && tempDir.deleteRecursively()) {
            println("Cleaned up test directory: ${tempDir.absolutePath}")
        } else {
             println("Could not clean up test directory.")
        }
    }

    /**
     * Helper function to create a temporary directory in the system's temp folder.
     */
    private fun createTempDirectory(prefix: String): java.io.File {
        return java.io.File(System.getProperty("java.io.tmpdir"), "$prefix_${System.currentTimeMillis()}")
    }


    @Test
    fun testSaveTripSummary_WritesCorrectCsvStructure() = runBlocking {
        // ARRANGE
        val mockTripData = TripData(
            distanceKm = 150.7f,
            averageSpeedFormatted = "65.2",
            drivingTimeFormatted = "3h 45m",
            fuelConsumedLiters = 12.5f,
            fuelLevelCurrent = 85.0f,
            coolantTempCurrent = "95 C",
            coolantTempStartC = "72 C",
            atzInfo = "ACTIVE"
        )

        // ACT
        repository.saveTripSummary(mockTripData)

        // ASSERT
        val files = tempDir.listFiles { _, name -> name.endsWith(".csv") }?.toList() ?: emptyList()
        assertEquals(1, files.size, "Should have exactly one CSV file created.")

        val csvFile = files.first()
        println("--- Generated CSV Content ---\n${csvFile.readText()}")

        // 1. Check if the file exists and has content
        assertTrue(csvFile.exists(), "CSV file must exist after execution.")
        assertTrue(csvFile.length() > 0, "CSV file must not be empty.")

        val csvContent = csvFile.readText()

        // 2. Verify the basic structure using regex matching on multiple lines
        // This pattern checks for mandatory headers and key data points being present.
        val expectedPattern = Regex("""\d{4}-\d{2}-\d{2},.*Distance,.*?km".*?Average Speed,.*km/h".*?Fuel Consumed,.*L".*?(?:Vehicle Info,.*Level,,).*?ATZ Status,Status,.*""")
        assertTrue(csvContent.containsMatchIn(expectedPattern), "CSV file must contain the expected header and key data points.")

        // 3. Check for specific values (e.g., distance)
        val distanceRegex = Regex("""^Date,.*Distance,.*?km".*?|.*?${mockTripData.distanceKm}""")
        assertTrue(csvContent.containsMatchIn(distanceRegex), "CSV must contain the specified trip distance.")
    }
}

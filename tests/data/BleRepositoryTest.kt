// tests/data/BleRepositoryTest.kt
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import org.mockito.Mockito;
import android.content.Context;

class BleRepositoryTest {

    private Context mockContext;
    private BleRepository bleRepository;

    @Before
    public void setup() {
        mockContext = Mockito.mock(Context.class);
        bleRepository = new BleRepository(mockContext);
    }

    @Test
    fun test_saveAndLoadLastMac() {
        final String macAddress = "00:1A:2B:3C:4D:5E";

        // 1. Action: Save the MAC address
        bleRepository.setLastConnectedMac(macAddress);
        
        // 2. Assertion: Verify persistence was attempted and retrieved correctly
        assertEquals(macAddress, bleRepository.getLastConnectedMac());
    }
}
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import services.ParkingService;

public class ArduinoSerialListener {
  private final String comPort;
  private final ParkingService parkingService;

  public ArduinoSerialListener(String comPort, ParkingService parkingService) {
    this.comPort = comPort;
    this.parkingService = parkingService;
  }

  public void start() {
    Thread thread = new Thread(() -> {
      try {
        String psCommand =
            "$port = New-Object System.IO.Ports.SerialPort '" + comPort + "',9600,'None',8,'one'; " +
            "$port.DtrEnable = $true; " +
            "$port.Open(); " +
            "Write-Output 'SERIAL_READY'; " +
            "while ($true) { " +
            "  try { $line = $port.ReadLine(); if ($line) { [Console]::Out.WriteLine($line) } } " +
            "  catch [System.TimeoutException] {} " +
            "}";

        Process process = new ProcessBuilder(
            "powershell.exe", "-NoProfile", "-Command", psCommand
        ).redirectErrorStream(true).start();

        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
          String line;
          while ((line = reader.readLine()) != null) {
            line = line.trim();
            if ("SERIAL_READY".equals(line)) {
              System.out.println("[ArduinoSerialListener] Listening on " + comPort);
              continue;
            }
            if (!line.startsWith("IN,") && !line.startsWith("OUT,")) continue;
            String[] parts = line.split(",");
            if (parts.length < 2) continue;
            String event = parts[0].trim();
            int available = Integer.parseInt(parts[1].trim());
            handleEvent(event, available);
          }
        }
      } catch (Exception e) {
        System.err.println("[ArduinoSerialListener] " + e.getMessage());
      }
    });
    thread.setDaemon(true);
    thread.start();
  }

  private void handleEvent(String event, int available) {
    System.out.println("[ARDUINO CSV] event=" + event + " available=" + available);
    if (parkingService != null) {
      parkingService.handleHardwareEvent("01", event, available);
    }
  }
}
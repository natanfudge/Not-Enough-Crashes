package fudge.notenoughcrashes.mixinhandlers;

import fudge.notenoughcrashes.NotEnoughCrashes;
import fudge.notenoughcrashes.config.NecConfig;
import fudge.notenoughcrashes.gui.CrashScreen;
import fudge.notenoughcrashes.stacktrace.CrashUtils;
import fudge.notenoughcrashes.utils.GlUtil;
import fudge.notenoughcrashes.utils.NecLocalization;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.CrashReport;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class InGameCatcher {
    private static final Logger LOGGER = LogManager.getLogger(NotEnoughCrashes.NAME + " In Game Crashes");

    private static int clientCrashCount = 0;
    private static int serverCrashCount = 0;
    public static boolean crashScreenActive = false;

    public static void handleClientCrash(CrashReport report) {
        clientCrashCount++;
        addInfoToCrash(report);

        resetStates();
//        boolean reported = report.getCause() instanceof CrashException;
//        LOGGER.fatal(reported ? "Reported" : "Unreported" + " exception thrown!", report.getCause());
        displayCrashScreen(report, clientCrashCount, true);
        // Continue game loop
        getClient().run();
    }

    private static void resetStates() {
        GlUtil.resetState();
//        StateManager.resetStates();
        resetModState();
        resetCriticalGameState();
    }

    public static void cleanupBeforeMinecraft() {
        if (getClient().getConnection() != null) {
            // Fix: Close the connection to avoid receiving packets from old server
            // when playing in another world (MC-128953)
            getClient().getConnection().getConnection().disconnect(Component.literal(String.format("[%s] Client crashed", NotEnoughCrashes.NAME)));
        }

        getClient().disconnect(new GenericMessageScreen(NecLocalization.translatedText("menu.savingLevel")), false);

    }

    private static void resetCriticalGameState() {
        getClient().disconnectWithSavingScreen();
    }

    private static void resetModState() {
//        NotEnoughCrashesApi.permanentDisposers.forEach(Runnable::run);
//        NotEnoughCrashesApi.oneTimeDisposers.forEach(Runnable::run);
//        NotEnoughCrashesApi.oneTimeDisposers.clear();
    }

    public static void handleServerCrash(CrashReport report) {
        serverCrashCount++;
        addInfoToCrash(report);
        cleanupBeforeMinecraft();
        displayCrashScreen(report, serverCrashCount, false);
    }

    private static Minecraft getClient() {
        return Minecraft.getInstance();
    }

    public static void addInfoToCrash(CrashReport report) {
        report.getSystemReport().setDetail("Client Crashes Since Restart", () -> String.valueOf(clientCrashCount));
        report.getSystemReport().setDetail("Integrated Server Crashes Since Restart", () -> String.valueOf(serverCrashCount));
    }

    public static void displayCrashScreen(CrashReport report, int crashCount, boolean clientCrash) {
        crashScreenActive = true;
        try {
            if (EntryPointCatcher.crashedDuringStartup()) {
                throw new IllegalStateException("Could not initialize startup crash screen");
            }
            if (crashCount > NecConfig.getCurrent().crashLimit()) {
                throw new IllegalStateException("The game has crashed an excessive amount of times");
            }

            CrashUtils.outputReport(report, clientCrash);

            // Display the crash screen
            getClient().setScreenAndShow(new CrashScreen(report));
        } catch (Throwable t) {
            crashScreenActive = false;
            // The crash screen has crashed. Report it normally instead.
            LOGGER.error("An uncaught exception occured while displaying the crash screen, making normal report instead", t);
            Minecraft.saveReport(getClient().gameDirectory, report);
            System.exit(report.getSaveFile() != null ? -1 : -2);
        }
    }
}

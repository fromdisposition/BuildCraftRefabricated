package buildcraft.fabric;

import buildcraft.builders.snapshot.BuildersServerPayload;
import buildcraft.builders.snapshot.ClientArchitectPreviews;
import buildcraft.builders.snapshot.ClientArchitectScans;
import buildcraft.builders.snapshot.ClientSnapshots;
import buildcraft.core.client.VolumeBoxRenderer;
import buildcraft.core.marker.volume.ClientVolumeBoxes;
import buildcraft.lib.client.guide.GuideManager;
import buildcraft.lib.debug.ClientDebuggables;
import buildcraft.lib.marker.MarkerCache;
import buildcraft.robotics.zone.ZonePlannerMapColours;
import buildcraft.transport.wire.ClientWireSystems;
import java.util.concurrent.atomic.AtomicInteger;

public final class BcClientSession {
   private static final AtomicInteger EPOCH = new AtomicInteger();

   private BcClientSession() {
   }

   public static int epoch() {
      return EPOCH.get();
   }

   public static boolean isCurrent(int epoch) {
      return EPOCH.get() == epoch;
   }

   public static void reset() {
      EPOCH.incrementAndGet();
      clearLevelState();
      MarkerCache.clearClientCaches();
      ClientWireSystems.INSTANCE.clear();
      ZonePlannerMapColours.clearSession();
      ClientSnapshots.INSTANCE.clear();
      BuildersServerPayload.clearClientParts();
      ClientDebuggables.clear();
      GuideManager.INSTANCE.clearGeneratedPages();
   }

   public static void onLevelChange() {
      EPOCH.incrementAndGet();
      clearLevelState();
      MarkerCache.clearClientCaches();
      ClientWireSystems.INSTANCE.clear();
      ClientSnapshots.INSTANCE.clearPending();
   }

   private static void clearLevelState() {
      ClientArchitectPreviews.INSTANCE.clear();
      ClientArchitectScans.INSTANCE.clear();
      ClientVolumeBoxes.INSTANCE.clear();
      VolumeBoxRenderer.clearCaches();
   }
}

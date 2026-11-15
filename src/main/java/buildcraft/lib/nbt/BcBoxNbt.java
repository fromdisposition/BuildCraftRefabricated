/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.nbt;

import buildcraft.lib.misc.data.Box;
import net.minecraft.core.BlockPos;

public final class BcBoxNbt {
   private BcBoxNbt() {
   }

   public static void write(BcValueOut output, Box box, String initKey, String prefix) {
      output.putBoolean(initKey, box.isInitialized());
      if (box.isInitialized()) {
         BlockPos min = box.min();
         BlockPos max = box.max();
         output.putInt(prefix + "minX", min.getX());
         output.putInt(prefix + "minY", min.getY());
         output.putInt(prefix + "minZ", min.getZ());
         output.putInt(prefix + "maxX", max.getX());
         output.putInt(prefix + "maxY", max.getY());
         output.putInt(prefix + "maxZ", max.getZ());
      }
   }

   public static void read(BcValueIn input, Box box, String initKey, String prefix) {
      if (input.getBooleanOr(initKey, false)) {
         box.reset();
         box.setMin(new BlockPos(input.getIntOr(prefix + "minX", 0), input.getIntOr(prefix + "minY", 0), input.getIntOr(prefix + "minZ", 0)));
         box.setMax(new BlockPos(input.getIntOr(prefix + "maxX", 0), input.getIntOr(prefix + "maxY", 0), input.getIntOr(prefix + "maxZ", 0)));
      }
   }
}

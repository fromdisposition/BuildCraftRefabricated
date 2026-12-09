/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.nbt;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public final class BcOwnerNbt {
   private BcOwnerNbt() {
   }

   public static void write(BcValueOut output, @Nullable GameProfile owner) {
      if (owner != null && BcAuth.id(owner) != null) {
         output.putString("ownerUUID", BcAuth.id(owner).toString());
         if (BcAuth.name(owner) != null) {
            output.putString("ownerName", BcAuth.name(owner));
         }
      }
   }

   @Nullable
   public static GameProfile read(BcValueIn input, @Nullable GameProfile current) {
      String uuidStr = input.getStringOr("ownerUUID", "");
      if (uuidStr.isEmpty()) {
         return current;
      }

      try {
         return new GameProfile(UUID.fromString(uuidStr), input.getStringOr("ownerName", "Unknown"));
      } catch (IllegalArgumentException e) {
         return null;
      }
   }
}

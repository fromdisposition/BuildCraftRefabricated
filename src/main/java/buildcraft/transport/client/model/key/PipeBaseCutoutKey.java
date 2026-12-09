/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client.model.key;

import buildcraft.api.transport.pipe.EnumPipeColourType;
import buildcraft.api.transport.pipe.PipeDefinition;
import buildcraft.api.transport.pipe.PipeFaceTex;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.world.item.DyeColor;

public final class PipeBaseCutoutKey {
   public final PipeDefinition definition;
   public final PipeFaceTex centerSprite;
   public final PipeFaceTex[] sideSprites;
   public final float[] connections;
   public final DyeColor colour;
   public final EnumPipeColourType colourType;
   /** Bitmask by face ordinal: sides connected to a TILE — those tube ends are open (see generator). */
   public final int tileConnections;
   private final int hashCode;

   PipeBaseCutoutKey(PipeModelKey key) {
      this.definition = key.definition;
      this.centerSprite = key.center;
      this.sideSprites = key.sides;
      this.connections = key.connected;
      this.tileConnections = key.tileConnections;
      EnumPipeColourType defColourType = key.getColourType();
      if (key.colour != null && canBakeCutoutColour(defColourType)) {
         this.colour = key.colour;
         this.colourType = defColourType;
      } else {
         this.colour = null;
         this.colourType = null;
      }

      this.hashCode = Objects.hash(
         System.identityHashCode(this.definition),
         this.centerSprite,
         Arrays.hashCode(this.sideSprites),
         Arrays.hashCode(this.connections),
         this.colour,
         this.colourType,
         this.tileConnections
      );
   }

   private static boolean canBakeCutoutColour(EnumPipeColourType type) {
      return type == EnumPipeColourType.BORDER_OUTER || type == EnumPipeColourType.BORDER_INNER || type == EnumPipeColourType.TRANSLUCENT;
   }

   @Override
   public int hashCode() {
      return this.hashCode;
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj == null) {
         return false;
      } else if (this.getClass() != obj.getClass()) {
         return false;
      } else {
         PipeBaseCutoutKey other = (PipeBaseCutoutKey)obj;
         if (this.definition != other.definition) {
            return false;
         } else if (this.centerSprite != other.centerSprite) {
            return false;
         } else if (this.colour != other.colour) {
            return false;
         } else if (this.colourType != other.colourType) {
            return false;
         } else if (this.tileConnections != other.tileConnections) {
            return false;
         } else {
            return !Arrays.equals(this.connections, other.connections) ? false : Arrays.equals(this.sideSprites, other.sideSprites);
         }
      }
   }

   @Override
   public String toString() {
      return "PipeBaseCutoutKey [center="
         + this.centerSprite
         + ", sides="
         + Arrays.toString(this.sideSprites)
         + ", connections="
         + Arrays.toString(this.connections)
         + "]";
   }
}

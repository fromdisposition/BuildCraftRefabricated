/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.misc;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public final class OptionallyDisabled<E> {
   @Nullable
   private final E object;
   @Nullable
   private final String reason;

   public OptionallyDisabled(E object) {
      this.object = object;
      this.reason = null;
   }

   public OptionallyDisabled(String reason) {
      this.object = null;
      this.reason = reason;
   }

   public boolean isPresent() {
      return this.object != null;
   }

   @Nonnull
   public E get() {
      E o = this.object;
      if (o != null) {
         return o;
      } else {
         throw new IllegalStateException("This object has been disabled! You must call isPresent() first!");
      }
   }

   @Nonnull
   public String getDisabledReason() {
      String r = this.reason;
      if (r != null) {
         return r;
      } else {
         throw new IllegalStateException("This object has not been disabled! You must call isPresent() first!");
      }
   }
}

/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.gui;

import buildcraft.lib.client.fluid.FluidGuiRenderer;
import buildcraft.lib.fluid.stack.FluidStack;

public class GuiFluid implements ISimpleDrawable {
   private final FluidStack stack;

   public GuiFluid(FluidStack stack) {
      this.stack = stack;
   }

   public FluidStack getStack() {
      return this.stack;
   }

   @Override
   public void drawAt(double x, double y) {
      BCGraphics graphics = GuiIcon.getGuiGraphics();
      if (graphics != null && this.stack != null && !this.stack.isEmpty()) {
         FluidGuiRenderer.drawFluidStack(graphics, (int)x, (int)y, 16, 16, this.stack);
      }
   }
}

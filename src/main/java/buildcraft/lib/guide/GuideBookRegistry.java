/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.guide;

import buildcraft.api.core.BCLog;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class GuideBookRegistry {
   public static final GuideBookRegistry INSTANCE = new GuideBookRegistry();
   private static final FileToIdConverter BOOKS = FileToIdConverter.json("compat/buildcraft/book");
   private final Map<Identifier, GuideBook> books = new HashMap<>();

   private GuideBookRegistry() {
   }

   public void reload(ResourceManager resourceManager) {
      this.books.clear();

      for (Map.Entry<Identifier, Resource> entry : BOOKS.listMatchingResources(resourceManager).entrySet()) {
         Identifier name = BOOKS.fileToId(entry.getKey());
         try (Reader reader = new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8)) {
            this.books.put(name, GuideBook.fromJson(name, JsonParser.parseReader(reader).getAsJsonObject()));
         } catch (Exception e) {
            BCLog.logger.warn("[lib.guide] Unable to load guide book " + name + " from " + entry.getKey(), e);
         }
      }
   }

   public Iterable<GuideBook> getAllEntries() {
      return this.books.values();
   }

   @Nullable
   public GuideBook getBook(String bookName) {
      return this.books.get(Identifier.parse(bookName));
   }
}

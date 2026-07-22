package me.mork.backpack.storage;

import me.mork.backpack.state.BackpackStorageState;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.*;
import java.util.Map;

public final class BackpackStorageSerializer {

    private BackpackStorageSerializer() {}

    public static byte[] serialize(BackpackStorageState state) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             BukkitObjectOutputStream oos = new BukkitObjectOutputStream(baos)) {

            Map<Integer, ItemStack[]> pages = state.getAllPages();
            oos.writeInt(pages.size());

            for (var entry : pages.entrySet()) {
                oos.writeInt(entry.getKey());
                oos.writeObject(entry.getValue());
            }

            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize BackpackStorageState", e);
        }
    }

    public static BackpackStorageState deserialize(byte[] data) {
        BackpackStorageState state = new BackpackStorageState();

        try (ByteArrayInputStream bais = new ByteArrayInputStream(data);
             BukkitObjectInputStream ois = new BukkitObjectInputStream(bais)) {

            int size = ois.readInt();
            for (int i = 0; i < size; i++) {
                int page = ois.readInt();
                ItemStack[] contents = (ItemStack[]) ois.readObject();
                state.setPage(page, contents);
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize BackpackStorageState", e);
        }

        return state;
    }
}

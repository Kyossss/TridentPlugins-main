package me.mork.backpack.config;

import me.mork.backpack.config.model.PageDefinition;
import org.bukkit.Material;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class BackpackConfig {

    /* =========================
       PAGE DEFINITIONS
       ========================= */

    private final Map<Integer, PageDefinition> pages = new HashMap<>();

    public void addPage(PageDefinition page) {
        Objects.requireNonNull(page, "page cannot be null");

        if (pages.containsKey(page.getPage())) {
            throw new IllegalStateException(
                    "Duplicate page definition: " + page.getPage()
            );
        }

        pages.put(page.getPage(), page);
    }

    public PageDefinition getPage(int page) {
        return pages.get(page);
    }

    public Map<Integer, PageDefinition> getPages() {
        return Collections.unmodifiableMap(pages);
    }

    /* =========================
       GENERAL UI
       ========================= */

    private String title;

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTitle(int page) {
        if (title == null) {
            return "Backpack • Page " + page;
        }
        return title.replace("{page}", String.valueOf(page));
    }

    /* =========================
       STORAGE / NAVIGATION UI
       ========================= */

    private Material lockedSlotMaterial = Material.WHITE_STAINED_GLASS_PANE;
    private String lockedSlotNexo;

    private Material unlockedSlotMaterial;
    private String unlockedSlotNexo;

    private boolean unlockAnimationEnabled = true;
    private long unlockAnimationSlotDelayTicks = 3L;

    private Material prevPageMaterial = Material.ARROW;
    private String prevPageNexo;

    private Material nextPageMaterial = Material.ARROW;
    private String nextPageNexo;

    private final Map<Integer, String> tierProgressNexo = new HashMap<>();

    public Material getUiLockedSlotMaterial() {
        return lockedSlotMaterial;
    }

    public String getUiLockedSlotNexo() {
        return lockedSlotNexo;
    }

    public Material getUiUnlockedSlotMaterial() {
        return unlockedSlotMaterial;
    }

    public String getUiUnlockedSlotNexo() {
        return unlockedSlotNexo;
    }

    public boolean isUnlockAnimationEnabled() {
        return unlockAnimationEnabled;
    }

    public long getUnlockAnimationSlotDelayTicks() {
        return unlockAnimationSlotDelayTicks;
    }

    public Material getPrevPageMaterial() {
        return prevPageMaterial;
    }

    public String getPrevPageNexo() {
        return prevPageNexo;
    }

    public Material getNextPageMaterial() {
        return nextPageMaterial;
    }

    public String getNextPageNexo() {
        return nextPageNexo;
    }

    public String getTierProgressNexo(int tier) {
        return tierProgressNexo.get(tier);
    }

    public Map<Integer, String> getAllTierProgressNexo() {
        return Collections.unmodifiableMap(tierProgressNexo);
    }

    /* =========================
       CONFIRM UI
       ========================= */

    private String confirmTitle;

    private Material confirmMaterial;
    private String confirmNexo;
    private String confirmName;
    private List<String> confirmLore;

    private Material cancelMaterial;
    private String cancelNexo;
    private String cancelName;
    private List<String> cancelLore;

    public String getConfirmTitle(int tier) {
        if (confirmTitle == null) {
            return "Confirm Tier " + tier;
        }
        return confirmTitle.replace("{tier}", String.valueOf(tier));
    }

    public Material getConfirmMaterial() {
        return confirmMaterial != null
                ? confirmMaterial
                : Material.LIME_STAINED_GLASS_PANE;
    }

    public String getConfirmNexo() {
        return confirmNexo;
    }

    public String getConfirmName() {
        return confirmName != null
                ? confirmName
                : "§aConfirm Unlock";
    }

    public List<String> getConfirmLore() {
        return confirmLore != null
                ? confirmLore
                : List.of("§7Unlock this tier.");
    }

    public Material getCancelMaterial() {
        return cancelMaterial != null
                ? cancelMaterial
                : Material.RED_STAINED_GLASS_PANE;
    }

    public String getCancelNexo() {
        return cancelNexo;
    }

    public String getCancelName() {
        return cancelName != null
                ? cancelName
                : "§cCancel";
    }

    public List<String> getCancelLore() {
        return cancelLore != null
                ? cancelLore
                : List.of("§7Return without unlocking.");
    }

    /* =========================
       DEBUG
       ========================= */

    private boolean debugEconomyChecks;
    private boolean debugStorage;
    private boolean debugUnlocks;
    private boolean debugUi;

    public boolean isDebugEconomyChecks() {
        return debugEconomyChecks;
    }

    public boolean isDebugStorage() {
        return debugStorage;
    }

    public boolean isDebugUnlocks() {
        return debugUnlocks;
    }

    public boolean isDebugUi() {
        return debugUi;
    }
    /* =========================
       INTERNAL SETTERS (LOADER)
       ========================= */

    public void setLockedSlot(Material material, String nexo) {
        this.lockedSlotMaterial =
                material != null ? material : this.lockedSlotMaterial;
        this.lockedSlotNexo = nexo;
    }

    public void setUnlockedSlot(Material material, String nexo) {
        this.unlockedSlotMaterial = material;
        this.unlockedSlotNexo = nexo;
    }

    public void setUnlockAnimation(boolean enabled, long slotDelayTicks) {
        this.unlockAnimationEnabled = enabled;
        this.unlockAnimationSlotDelayTicks = Math.max(1L, slotDelayTicks);
    }

    public void setPrevPage(Material material, String nexo) {
        this.prevPageMaterial =
                material != null ? material : this.prevPageMaterial;
        this.prevPageNexo = nexo;
    }

    public void setNextPage(Material material, String nexo) {
        this.nextPageMaterial =
                material != null ? material : this.nextPageMaterial;
        this.nextPageNexo = nexo;
    }

    public void setTierProgressNexo(int tier, String nexo) {
        if (tier < 1) {
            throw new IllegalArgumentException(
                    "tier must be >= 1"
            );
        }
        this.tierProgressNexo.put(tier, nexo);
    }

    public void setConfirmTitle(String title) {
        this.confirmTitle = title;
    }

    public void setConfirmButton(
            Material material,
            String nexo,
            String name,
            List<String> lore
    ) {
        this.confirmMaterial = material;
        this.confirmNexo = nexo;
        this.confirmName = name;
        this.confirmLore = lore;
    }

    public void setCancelButton(
            Material material,
            String nexo,
            String name,
            List<String> lore
    ) {
        this.cancelMaterial = material;
        this.cancelNexo = nexo;
        this.cancelName = name;
        this.cancelLore = lore;
    }

    public void setDebugEconomyChecks(boolean debugEconomyChecks) {
        this.debugEconomyChecks = debugEconomyChecks;
    }

    public void setDebugStorage(boolean debugStorage) {
        this.debugStorage = debugStorage;
    }

    public void setDebugUnlocks(boolean debugUnlocks) {
        this.debugUnlocks = debugUnlocks;
    }

    public void setDebugUi(boolean debugUi) {
        this.debugUi = debugUi;
    }
}

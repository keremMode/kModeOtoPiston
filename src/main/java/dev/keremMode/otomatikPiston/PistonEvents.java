package dev.keremMode.otomatikPiston;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

public class PistonEvents implements Listener {

    private final OtomatikPiston plugin;

    private static final Set<Material> EKILEBILIR_BITKILER = EnumSet.of(
            Material.WHEAT,
            Material.CARROTS,
            Material.POTATOES,
            Material.BEETROOTS
    );

    private static final Set<Material> BLOK_URUNLER = EnumSet.of(
            Material.MELON,
            Material.PUMPKIN,
            Material.SUGAR_CANE,
            Material.BAMBOO,
            Material.CACTUS,
            Material.KELP,
            Material.KELP_PLANT
    );

    private static final BlockFace[] FACES = {
            BlockFace.NORTH, BlockFace.SOUTH,
            BlockFace.EAST, BlockFace.WEST,
            BlockFace.UP, BlockFace.DOWN
    };

    private static final Material CAVE_VINES;
    private static final Material CAVE_VINES_PLANT;
    private static final Material GLOW_BERRIES;

    private static Method isBerries;
    private static Method setBerries;
    private static boolean caveVinesSupported = false;

    static {
        CAVE_VINES = Material.getMaterial("CAVE_VINES");
        CAVE_VINES_PLANT = Material.getMaterial("CAVE_VINES_PLANT");
        GLOW_BERRIES = Material.getMaterial("GLOW_BERRIES");

        if (CAVE_VINES != null) {
            try {
                Class<?> caveVinesClass = Class.forName("org.bukkit.block.data.type.CaveVines");
                isBerries = caveVinesClass.getMethod("isBerries");
                setBerries = caveVinesClass.getMethod("setBerries", boolean.class);
                caveVinesSupported = true;
            } catch (Exception ignored) {
            }
        }
    }

    public PistonEvents(OtomatikPiston plugin) {
        this.plugin = plugin;
    }

    private boolean isPiston(Material material) {
        return material == Material.PISTON || material == Material.STICKY_PISTON;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!plugin.isPluginEnabled()) return;
        if (plugin.isWorldDisabled(event.getBlock().getWorld().getName())) return;

        Block koyulanBlok = event.getBlockPlaced();
        Material type = koyulanBlok.getType();

        if (isPiston(type)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> kontrolEtVeKir(koyulanBlok), 1L);
        } else if (BLOK_URUNLER.contains(type)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> etraftaBanaBakanPistonVarMi(koyulanBlok), 2L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockGrow(BlockGrowEvent event) {
        if (!plugin.isPluginEnabled()) return;

        Block block = event.getBlock();

        if (plugin.isWorldDisabled(block.getWorld().getName())) return;

        Material type = block.getType();

        boolean isAgeableCrop = EKILEBILIR_BITKILER.contains(type)
                || type == Material.COCOA
                || type == Material.NETHER_WART
                || type == Material.SWEET_BERRY_BUSH;

        if (isAgeableCrop && event.getNewState().getBlockData() instanceof Ageable ageable) {
            if (ageable.getAge() < ageable.getMaximumAge()) {
                return;
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (block.getType() != Material.AIR) {
                cevredekiPistonlariKontrolEt(block);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockSpread(BlockSpreadEvent event) {
        if (!plugin.isPluginEnabled()) return;
        if (plugin.isWorldDisabled(event.getSource().getWorld().getName())) return;

        Block block = event.getBlock();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (block.getType() != Material.AIR) {
                cevredekiPistonlariKontrolEt(block);
            }
        }, 1L);
    }

    private void cevredekiPistonlariKontrolEt(Block bitkiBlogu) {
        for (BlockFace face : FACES) {
            Block yanBlok = bitkiBlogu.getRelative(face);
            if (isPiston(yanBlok.getType())) {
                kontrolEtVeKir(yanBlok);
            }
        }
    }

    private void etraftaBanaBakanPistonVarMi(Block bitkiBlogu) {
        int bx = bitkiBlogu.getX();
        int by = bitkiBlogu.getY();
        int bz = bitkiBlogu.getZ();

        for (BlockFace face : FACES) {
            Block yanBlok = bitkiBlogu.getRelative(face);
            if (isPiston(yanBlok.getType()) && yanBlok.getBlockData() instanceof Directional dir) {
                Block hedef = yanBlok.getRelative(dir.getFacing());
                if (hedef.getX() == bx && hedef.getY() == by && hedef.getZ() == bz) {
                    kontrolEtVeKir(yanBlok);
                }
            }
        }
    }

    private void kontrolEtVeKir(Block pistonBlogu) {
        if (!(pistonBlogu.getBlockData() instanceof Directional directional)) return;

        Block hedefBlock = pistonBlogu.getRelative(directional.getFacing());
        Material t = hedefBlock.getType();

        if (t == Material.AIR) return;

        boolean islemYapildi = false;

        if (EKILEBILIR_BITKILER.contains(t)) {
            if (!plugin.isBlockEnabled(t.name().toLowerCase())) return;

            if (hedefBlock.getBlockData() instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()) {
                otomatikEkVeUrunVer(hedefBlock);
                islemYapildi = true;
            }
        } else if (t == Material.SWEET_BERRY_BUSH) {
            if (!plugin.isBlockEnabled("sweet_berry_bush")) return;

            if (hedefBlock.getBlockData() instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()) {
                harvestSweetBerry(hedefBlock, ageable);
                islemYapildi = true;
            }
        } else if (t == Material.COCOA) {
            if (!plugin.isBlockEnabled("cocoa")) return;

            if (hedefBlock.getBlockData() instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()) {
                hedefBlock.breakNaturally();
                islemYapildi = true;
            }
        } else if (t == Material.NETHER_WART) {
            if (!plugin.isBlockEnabled("nether_wart")) return;

            if (hedefBlock.getBlockData() instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()) {
                hedefBlock.breakNaturally();
                islemYapildi = true;
            }
        } else if (isCaveVines(t)) {
            if (!plugin.isBlockEnabled("glow_berries")) return;

            if (hasBerries(hedefBlock)) {
                harvestGlowBerries(hedefBlock);
                islemYapildi = true;
            }
        } else if (BLOK_URUNLER.contains(t)) {
            String configKey = t.name().toLowerCase();
            if (t == Material.KELP_PLANT) configKey = "kelp";

            if (!plugin.isBlockEnabled(configKey)) return;

            hedefBlock.breakNaturally();
            islemYapildi = true;
        }

        if (islemYapildi) {
            pistonBlogu.getWorld().playSound(pistonBlogu.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.5f, 1.2f);
        }
    }

    private boolean isCaveVines(Material material) {
        return material == CAVE_VINES || material == CAVE_VINES_PLANT;
    }

    private boolean hasBerries(Block block) {
        if (!caveVinesSupported) return false;
        try {
            return (Boolean) isBerries.invoke(block.getBlockData());
        } catch (Exception e) {
            return false;
        }
    }

    private void harvestGlowBerries(Block block) {
        if (!caveVinesSupported || GLOW_BERRIES == null) return;
        try {
            BlockData data = block.getBlockData();
            setBerries.invoke(data, false);
            block.setBlockData(data);
            block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(GLOW_BERRIES, 1));
        } catch (Exception ignored) {
        }
    }

    private void harvestSweetBerry(Block block, Ageable ageable) {
        Collection<ItemStack> drops = block.getDrops();
        for (ItemStack item : drops) {
            if (item.getType() == Material.SWEET_BERRIES) {
                block.getWorld().dropItemNaturally(block.getLocation(), item);
            }
        }
        ageable.setAge(1);
        block.setBlockData(ageable);
    }

    private void otomatikEkVeUrunVer(Block bitkiBlogu) {
        Collection<ItemStack> drops = bitkiBlogu.getDrops();
        Material gerekenTohum = switch (bitkiBlogu.getType()) {
            case WHEAT -> Material.WHEAT_SEEDS;
            case BEETROOTS -> Material.BEETROOT_SEEDS;
            case POTATOES -> Material.POTATO;
            case CARROTS -> Material.CARROT;
            default -> null;
        };

        if (gerekenTohum == null) return;

        boolean tohumBulunduVeSilindi = false;

        for (ItemStack item : drops) {
            if (item.getType() == gerekenTohum && item.getAmount() > 0) {
                item.setAmount(item.getAmount() - 1);
                tohumBulunduVeSilindi = true;
                break;
            }
        }

        if (tohumBulunduVeSilindi) {
            for (ItemStack item : drops) {
                if (item.getAmount() > 0) {
                    bitkiBlogu.getWorld().dropItemNaturally(bitkiBlogu.getLocation(), item);
                }
            }

            Ageable ageable = (Ageable) bitkiBlogu.getBlockData();
            ageable.setAge(0);
            bitkiBlogu.setBlockData(ageable);
        } else {
            bitkiBlogu.breakNaturally();
        }
    }
}

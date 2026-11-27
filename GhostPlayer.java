package dev.kak1x.fx;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Клиентский клон игрока. Скин подтягивается автоматически по профилю (UUID) из списка игроков.
 * Не взаимодействует с миром: нет коллизий, гравитации, по нему нельзя ударить.
 */
public final class GhostPlayer extends OtherClientPlayerEntity {
    private static int nextId = -1_000_000;

    private float lastScale = 1f;
    private boolean wingsOn;
    private ItemStack savedChest = ItemStack.EMPTY;

    public GhostPlayer(ClientWorld world, GameProfile profile) {
        super(world, profile);
        this.noClip = true;
        this.setNoGravity(true);
        this.setId(nextId--);
    }

    // сознательно без @Override: если сигнатура в версии чуть другая, это не ломает сборку
    public boolean canHit() { return false; }
    public boolean isAttackable() { return false; }
    public boolean shouldRenderName() { return false; }

    /** Применить позу: размер, свечение, красная вспышка, крылья (элитры). */
    public void apply(Pose p) {
        if (Math.abs(p.scale - lastScale) > 0.002f) {
            EntityAttributeInstance inst = this.getAttributeInstance(EntityAttributes.SCALE);
            if (inst != null) inst.setBaseValue(p.scale);
            lastScale = p.scale;
        }
        this.setGlowing(p.glow);
        this.deathTime = Math.max(0, Math.min(20, Math.round(p.death * 20f))); // падение как при смерти
        if (p.hurt) {
            this.hurtTime = 10;
            this.maxHurtTime = 10;
        }
        if (p.wings != wingsOn) {
            wingsOn = p.wings;
            if (wingsOn) {
                savedChest = this.getEquippedStack(EquipmentSlot.CHEST).copy();
                this.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            } else {
                this.equipStack(EquipmentSlot.CHEST, savedChest);
            }
            this.setFlag(7, wingsOn); // 7 = планирование: крылья раскрыты
        }
        this.setPitch(p.pitch);
    }
}

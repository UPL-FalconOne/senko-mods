package dev.senko.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Finds the living entity under the crosshair (up to 20 blocks) and keeps it for ~3s after looking away. */
public final class TargetTracker {
	public static final double REACH = 20.0;
	public static final long HOLD_MS = 3000, FADE_MS = 500;

	public enum Rank {
		HOSTILE(Draw.MG, "HOSTILE"), NEUTRAL(Draw.AM, "NEUTRAL"), PASSIVE(Draw.CY, "PASSIVE"), PLAYER(Draw.CY, "PLAYER"),
		MINI_BOSS(Draw.PUR, "MINI-BOSS"), BOSS(Draw.ORG, "BOSS");
		public final int color; public final String label;
		Rank(int color, String label) { this.color = color; this.label = label; }
	}

	private static LivingEntity target;
	private static long lastSeen;

	public static void tick(Minecraft mc) {
		Player p = mc.player;
		if (p == null || mc.level == null) { target = null; return; }
		LivingEntity hit = pick(p);
		long now = System.currentTimeMillis();
		if (hit != null) { target = hit; lastSeen = now; }
		if (target != null && (now - lastSeen > HOLD_MS + FADE_MS || target.level() != p.level())) target = null;
	}

	public static LivingEntity target() { return target; }

	/** 1 while looking at it, fading to 0 over the last half second of the hold time. */
	public static float alpha() {
		if (target == null) return 0f;
		long age = System.currentTimeMillis() - lastSeen;
		if (age <= HOLD_MS) return 1f;
		return Math.max(0f, 1f - (age - HOLD_MS) / (float) FADE_MS);
	}

	private static LivingEntity pick(Player p) {
		Vec3 eye = p.getEyePosition(1f);
		Vec3 look = p.getViewVector(1f);
		Vec3 end = eye.add(look.scale(REACH));
		HitResult bh = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		double dist = bh.getType() != HitResult.Type.MISS ? bh.getLocation().distanceTo(eye) : REACH;
		end = eye.add(look.scale(dist));
		AABB box = p.getBoundingBox().expandTowards(look.scale(dist)).inflate(1.0);
		EntityHitResult er = ProjectileUtil.getEntityHitResult(p, eye, end, box,
				e -> !e.isSpectator() && e.isPickable() && !e.isInvisible(), dist * dist);
		if (er == null) return null;
		Entity e = er.getEntity();
		if (e instanceof EnderDragonPart part) e = part.parentMob;
		if (e instanceof LivingEntity le && !(le instanceof ArmorStand) && le.isAlive()) return le;
		return null;
	}

	public static Rank rank(LivingEntity e) {
		EntityType<?> t = e.getType();
		if (t == EntityTypes.WARDEN || t == EntityTypes.WITHER || t == EntityTypes.ENDER_DRAGON) return Rank.BOSS;
		if (t == EntityTypes.ELDER_GUARDIAN || t == EntityTypes.EVOKER || t == EntityTypes.RAVAGER || t == EntityTypes.PIGLIN_BRUTE) return Rank.MINI_BOSS;
		if (e instanceof Player) return Rank.PLAYER;
		if (e instanceof Enemy) return Rank.HOSTILE;
		if (e instanceof NeutralMob) return Rank.NEUTRAL;
		return Rank.PASSIVE;
	}

	private TargetTracker() {}
}

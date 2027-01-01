package com.voicechatspells.client;

import com.voicechatspells.network.CircleFxPayload;
import com.voicechatspells.registry.ModParticles;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteSet;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;

/** Circulos magicos: quadrados texturados com orientacao fixa, que rodam, crescem e desvanecem. */
public final class MagicCircles {
	private static FabricSpriteSet sprites;

	private MagicCircles() {
	}

	static void init() {
		ParticleProviderRegistry.getInstance().register(ModParticles.MAGIC_CIRCLE, set -> {
			sprites = set;
			return (options, level, x, y, z, xSpeed, ySpeed, zSpeed, random) -> null;
		});
		ClientPlayNetworking.registerGlobalReceiver(CircleFxPayload.TYPE, (payload, context) -> {
			ClientLevel level = context.client().level;
			if (level != null && sprites != null) {
				context.client().particleEngine.add(new Circle(level, payload));
			}
		});
	}

	private static final class Circle extends SingleQuadParticle {
		private final CircleFxPayload fx;
		private final Entity follow;
		private final double offsetY;

		Circle(ClientLevel level, CircleFxPayload fx) {
			super(level, fx.x(), fx.y(), fx.z(), sprites.get(Math.floorMod(fx.style(), 6), 5));
			this.fx = fx;
			this.follow = fx.follow() >= 0 ? level.getEntity(fx.follow()) : null;
			this.offsetY = follow == null ? 0.0 : fx.y() - follow.getY();
			this.lifetime = Math.max(4, fx.ticks());
			this.quadSize = fx.radius();
			this.rCol = (fx.color() >> 16 & 0xFF) / 255.0F;
			this.gCol = (fx.color() >> 8 & 0xFF) / 255.0F;
			this.bCol = (fx.color() & 0xFF) / 255.0F;
			this.alpha = 0.0F;
		}

		@Override
		public void tick() {
			this.xo = this.x;
			this.yo = this.y;
			this.zo = this.z;
			if (this.age++ >= this.lifetime) {
				this.remove();
				return;
			}
			if (follow != null && !follow.isRemoved()) {
				this.setPos(follow.getX(), follow.getY() + offsetY, follow.getZ());
			}
		}

		@Override
		public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
			float time = this.age + partialTick;
			float grow = Math.min(1.0F, time / 6.0F);
			this.alpha = Math.max(0.0F, Math.min(1.0F, Math.min(time / 4.0F, (this.lifetime - time) / 8.0F)));
			this.quadSize = fx.radius() * (0.4F + 0.6F * grow * (2.0F - grow));
			float spin = time * fx.spin() * (float)(Math.PI / 180.0);
			Quaternionf facing = new Quaternionf()
					.rotateY((float)Math.toRadians(-fx.yaw()))
					.rotateX((float)Math.toRadians(fx.pitch()))
					.rotateZ(spin);
			// As duas faces, para se ver dos dois lados.
			this.extractRotatedQuad(state, camera, facing, partialTick);
			this.extractRotatedQuad(state, camera, new Quaternionf(facing).rotateY((float)Math.PI), partialTick);
		}

		@Override
		protected SingleQuadParticle.Layer getLayer() {
			return SingleQuadParticle.Layer.bySprite(this.sprite);
		}

		/** Os circulos brilham mesmo de noite. */
		public int getLightCoords(float partialTick) {
			return 0xF000F0;
		}
	}
}

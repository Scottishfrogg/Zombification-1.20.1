package net.scottishfrogg.zombification;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class UndeadPlayerRenderer extends LivingEntityRenderer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    private static final ResourceLocation ZOMBIE_TEXTURE = new ResourceLocation("textures/entity/zombie/zombie.png");
    private static final ResourceLocation SKELETON_TEXTURE = new ResourceLocation("textures/entity/skeleton/skeleton.png");
    private final ResourceLocation texture;
    public UndeadPlayerRenderer(EntityRendererProvider.Context context, Form form) {
        super(context, new HumanoidModel<>(context.bakeLayer(form == Form.SKELETON ? ModelLayers.SKELETON : ModelLayers.ZOMBIE)), 0.5F);
        this.texture = form == Form.SKELETON ? SKELETON_TEXTURE : ZOMBIE_TEXTURE;
        ModelLayerLocation innerLayer = form == Form.SKELETON ? ModelLayers.SKELETON_INNER_ARMOR : ModelLayers.ZOMBIE_INNER_ARMOR;
        ModelLayerLocation outerLayer = form == Form.SKELETON ? ModelLayers.SKELETON_OUTER_ARMOR : ModelLayers.ZOMBIE_OUTER_ARMOR;
        HumanoidModel<AbstractClientPlayer> innerModel = new HumanoidModel<>(context.bakeLayer(innerLayer));
        HumanoidModel<AbstractClientPlayer> outerModel = new HumanoidModel<>(context.bakeLayer(outerLayer));
        this.addLayer(new HumanoidArmorLayer<>(this, innerModel, outerModel, context.getModelManager()));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.addLayer(new ElytraLayer<>(this, context.getModelSet()));
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
    }
    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) {
        return this.texture;
    }
    @Override
    public void render(AbstractClientPlayer player, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.setModelProperties(player);
        super.render(player, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
    @Override
    protected void scale(AbstractClientPlayer player, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }
    @Override
    protected void setupRotations(AbstractClientPlayer player, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        float swimAmount = player.getSwimAmount(partialTick);
        super.setupRotations(player, poseStack, ageInTicks, rotationYaw, partialTick);
        if (player.isFallFlying()) {
            float flyTicks = player.getFallFlyingTicks() + partialTick;
            float flyAmount = Mth.clamp(flyTicks * flyTicks / 100.0F, 0.0F, 1.0F);
            if (!player.isAutoSpinAttack()) poseStack.mulPose(Axis.XP.rotationDegrees(flyAmount * (-90.0F - player.getXRot())));
            Vec3 view = player.getViewVector(partialTick);
            Vec3 motion = player.getDeltaMovementLerped(partialTick);
            double motionLength = motion.horizontalDistanceSqr();
            double viewLength = view.horizontalDistanceSqr();
            if (motionLength > 0.0D && viewLength > 0.0D) {
                double dot = (motion.x * view.x + motion.z * view.z) / Math.sqrt(motionLength * viewLength);
                double cross = motion.x * view.z - motion.z * view.x;
                poseStack.mulPose(Axis.YP.rotation((float) (Math.signum(cross) * Math.acos(dot))));
            }
        } else if (swimAmount > 0.0F) {
            float angle = player.isInWater() ? -90.0F - player.getXRot() : -90.0F;
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swimAmount, 0.0F, angle)));
            if (player.isVisuallySwimming()) poseStack.translate(0.0F, -1.0F, 0.3F);
        }
    }
    public void renderArm(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, HumanoidArm arm) {
        HumanoidModel<AbstractClientPlayer> model = this.getModel();
        this.setModelProperties(player);
        model.attackTime = 0.0F;
        model.crouching = false;
        model.swimAmount = 0.0F;
        model.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        part.xRot = 0.0F;
        part.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(this.texture)), packedLight, OverlayTexture.NO_OVERLAY);
    }
    private void setModelProperties(AbstractClientPlayer player) {
        HumanoidModel<AbstractClientPlayer> model = this.getModel();
        if (player.isSpectator()) {
            model.setAllVisible(false);
            model.head.visible = true;
            model.hat.visible = true;
            return;
        }
        model.setAllVisible(true);
        model.crouching = player.isCrouching();
        HumanoidModel.ArmPose mainPose = getArmPose(player, InteractionHand.MAIN_HAND);
        HumanoidModel.ArmPose offPose = getArmPose(player, InteractionHand.OFF_HAND);
        if (mainPose.isTwoHanded()) offPose = player.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        if (player.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = mainPose;
            model.leftArmPose = offPose;
        } else {
            model.rightArmPose = offPose;
            model.leftArmPose = mainPose;
        }
    }
    private static HumanoidModel.ArmPose getArmPose(AbstractClientPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return HumanoidModel.ArmPose.EMPTY;
        if (player.getUsedItemHand() == hand && player.getUseItemRemainingTicks() > 0) {
            UseAnim anim = stack.getUseAnimation();
            if (anim == UseAnim.BLOCK) return HumanoidModel.ArmPose.BLOCK;
            if (anim == UseAnim.BOW) return HumanoidModel.ArmPose.BOW_AND_ARROW;
            if (anim == UseAnim.SPEAR) return HumanoidModel.ArmPose.THROW_SPEAR;
            if (anim == UseAnim.CROSSBOW) return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
            if (anim == UseAnim.SPYGLASS) return HumanoidModel.ArmPose.SPYGLASS;
            if (anim == UseAnim.TOOT_HORN) return HumanoidModel.ArmPose.TOOT_HORN;
            if (anim == UseAnim.BRUSH) return HumanoidModel.ArmPose.BRUSH;
        } else if (!player.swinging && stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        HumanoidModel.ArmPose forgePose = IClientItemExtensions.of(stack).getArmPose(player, hand, stack);
        return forgePose != null ? forgePose : HumanoidModel.ArmPose.ITEM;
    }
}

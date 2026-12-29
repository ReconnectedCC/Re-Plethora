package io.sc3.plethora.gameplay.client.neural;

import io.sc3.plethora.Plethora;
import io.sc3.plethora.gameplay.registry.Registration.ModItems;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.client.render.entity.model.EntityModelPartNames.*;

public final class MobNeuralInterfaceRenderer<T extends MobEntity, M extends EntityModel<T>> extends FeatureRenderer<T, M> {
  private static final RenderLayer LAYER = RenderLayer.getEntityCutout(Identifier.of(Plethora.MOD_ID, "textures/models/neural_interface.png"));
  private static final ModelPart VISOR = new NeuralInterfaceModel().head;
  private static final ModelPart MONOCLE = monocle(0);
  private static final ModelPart SIDE_MONOCLE = monocle((float) -Math.PI / 2);

  private static ModelPart monocle(float yaw) {
    return new ModelData().getRoot().addChild("monocle",
      ModelPartBuilder.create().uv(14, 0).cuboid(-1.5f, -1.5f, -1, 3, 3, 1),
      ModelTransform.rotation(0, yaw, 0)).createPart(22, 9);
  }

  private M model;
  private Placement placement;

  private MobNeuralInterfaceRenderer(MobEntityRenderer<T, M> renderer, Placement placement) {
    super(renderer);
    this.model = renderer.getModel();
    this.placement = placement;
  }

  public static void register() {
    LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
      if (!(renderer instanceof MobEntityRenderer<?, ?> mob)) return;
      Placement placement = placementFor(mob.getModel());
      if (placement != null) helper.register(new MobNeuralInterfaceRenderer<>(mob, placement));
    });
  }

  // Offsets in model pixels, relative to the last pivot in the animated part hierarchy.
  private record Placement(ModelPart part, float x, float y, float z, String... path) {}

  private static @Nullable Placement placementFor(EntityModel<?> model) {
    if (model instanceof PiglinEntityModel<?>) return new Placement(VISOR, 1, 0, 0);
    if (model instanceof ModelWithHead) return new Placement(VISOR, 0, 0, 0);
    if (model instanceof HorseEntityModel<?>) return new Placement(SIDE_MONOCLE, 3, -9.5f, 0.5f);
    if (model instanceof ChickenEntityModel<?>) return new Placement(MONOCLE, 1, -4, -2);
    if (model instanceof CowEntityModel<?>) return new Placement(VISOR, 0, 4, -2);
    if (model instanceof PigEntityModel<?>) return new Placement(VISOR, 0, 4, -4);
    if (model instanceof SheepEntityModel<?>) return new Placement(VISOR, -1, 2, -2);
    if (model instanceof PolarBearEntityModel<?>) return new Placement(VISOR, 0, 3.5f, 1);
    if (model instanceof WolfEntityModel<?>) return new Placement(VISOR, 0, 3, 2);
    if (model instanceof OcelotEntityModel<?>) return new Placement(MONOCLE, 1.5f, -0.5f, -3);
    if (model instanceof FoxEntityModel<?>) return new Placement(VISOR, 1, 4.5f, -1);
    if (model instanceof PandaEntityModel<?>) return new Placement(VISOR, 2.5f, 3, 0);
    if (model instanceof TurtleEntityModel<?>) return new Placement(VISOR, -1, 4, 1);
    if (model instanceof GoatEntityModel<?>) return new Placement(SIDE_MONOCLE, 2, -1, -1, NOSE);
    if (model instanceof HoglinEntityModel<?>) return new Placement(SIDE_MONOCLE, 7, -1, -11);
    if (model instanceof TadpoleEntityModel<?>) return new Placement(MONOCLE, 0, 0, 0, BODY);
    if (model instanceof ShulkerEntityModel<?>) return new Placement(MONOCLE, 1.5f, 3, -3);

    if (model instanceof CreeperEntityModel<?>) return new Placement(VISOR, 0, -1, 0, HEAD);
    if (model instanceof IronGolemEntityModel<?>) return new Placement(VISOR, 0, -2, -1.5f, HEAD);
    if (model instanceof SnowGolemEntityModel<?>) return new Placement(VISOR, 0, 0, 0, HEAD);
    if (model instanceof BlazeEntityModel<?>) return new Placement(VISOR, 0, 3, 0, HEAD);
    if (model instanceof SpiderEntityModel<?>) return new Placement(VISOR, 0, 2, -4, HEAD);
    if (model instanceof CamelEntityModel<?>) return new Placement(SIDE_MONOCLE, 3.5f, -19, -13, BODY, HEAD);
    if (model instanceof RavagerEntityModel) return new Placement(VISOR, 4, -5, -10, NECK, HEAD);
    if (model instanceof SnifferEntityModel<?>) return new Placement(SIDE_MONOCLE, 6.5f, -2, -8, BONE, BODY, HEAD);
    if (model instanceof WardenEntityModel<?>) return new Placement(VISOR, 4, -5, -1, BONE, BODY, HEAD);
    if (model instanceof ArmadilloEntityModel) return new Placement(SIDE_MONOCLE, 1.5f, 1, 0, BODY, HEAD, "head_cube");
    if (model instanceof BreezeEntityModel<?>) return new Placement(VISOR, 0, 0, 0, BODY, HEAD);
    if (model instanceof BatEntityModel) return new Placement(MONOCLE, 1.5f, 0, -3, HEAD);
    if (model instanceof ParrotEntityModel) return new Placement(SIDE_MONOCLE, 1, 0, 0, HEAD);
    if (model instanceof AllayEntityModel || model instanceof VexEntityModel) return new Placement(MONOCLE, 1, -2, -2.5f, HEAD);
    if (model instanceof WitherEntityModel<?>) return new Placement(VISOR, 0, 3, 0, "center_head");
    if (model instanceof SlimeEntityModel<?> || model instanceof MagmaCubeEntityModel<?>) return new Placement(VISOR, 0, 23, 0);
    if (model instanceof SilverfishEntityModel<?> || model instanceof EndermiteEntityModel<?>) return new Placement(MONOCLE, 0, 1, -1, "segment0");
    if (model instanceof GhastEntityModel<?>) return new Placement(VISOR, 4, 4, -4, BODY);
    if (model instanceof StriderEntityModel<?>) return new Placement(VISOR, 4, 3, -4, BODY);
    if (model instanceof PhantomEntityModel<?>) return new Placement(MONOCLE, 1.5f, -0.5f, -5, BODY, HEAD);
    if (model instanceof FrogEntityModel<?>) return new Placement(MONOCLE, 2, -2, -7, BODY, HEAD);
    if (model instanceof GuardianEntityModel) return new Placement(MONOCLE, 0, 16, 0, HEAD, "eye");
    if (model instanceof SquidEntityModel<?>) return new Placement(VISOR, 2, 3, -2, BODY);
    if (model instanceof DolphinEntityModel<?>) return new Placement(VISOR, 0, 4, 1, BODY, HEAD);
    if (model instanceof CodEntityModel<?> || model instanceof SalmonEntityModel<?>) return new Placement(SIDE_MONOCLE, 1, 0, -1.5f, HEAD);
    if (model instanceof SmallTropicalFishEntityModel<?> || model instanceof LargeTropicalFishEntityModel<?>) return new Placement(SIDE_MONOCLE, 1, 0, -1.5f, BODY);
    if (model instanceof SmallPufferfishEntityModel<?>) return new Placement(MONOCLE, 0, -1, -1.5f, BODY);
    if (model instanceof MediumPufferfishEntityModel<?>) return new Placement(MONOCLE, 1, -2.5f, -2.5f, BODY);
    if (model instanceof LargePufferfishEntityModel<?>) return new Placement(VISOR, 0, 0, 0, BODY);
    return null;
  }

  @Override
  public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, T mob, float limbAngle,
           float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
    if (!mob.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.NEURAL_INTERFACE) || mob.isInvisible()) return;

    // Some renderers switch models, for example when a pufferfish inflates.
    if (model != getContextModel()) {
      model = getContextModel();
      placement = placementFor(model);
    }
    if (placement == null) return;

    ModelPart head;
    if (model instanceof ModelWithHead headed) {
      head = headed.getHead();
    } else if (model instanceof AnimalModel<?> animal) {
      var parts = animal.getHeadParts().iterator();
      if (!parts.hasNext()) return;
      head = parts.next();
    } else if (model instanceof SinglePartEntityModel<?> single) {
      head = single.getPart();
    } else if (model instanceof ShulkerEntityModel<?> shulker) {
      head = shulker.getHead();
    } else {
      return;
    }

    matrices.push();
    try {
      head.rotate(matrices);
      for (String child : placement.path) {
        if (!head.hasChild(child)) return;
        head = head.getChild(child);
        head.rotate(matrices);
      }
      matrices.translate(placement.x / 16, placement.y / 16, placement.z / 16);
      placement.part.render(matrices, consumers.getBuffer(LAYER), light, OverlayTexture.DEFAULT_UV);
    } finally {
      matrices.pop();
    }
  }
}

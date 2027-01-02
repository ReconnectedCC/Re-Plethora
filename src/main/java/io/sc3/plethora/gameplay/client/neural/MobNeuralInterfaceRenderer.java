package io.sc3.plethora.gameplay.client.neural;

import io.sc3.plethora.Plethora;
import io.sc3.plethora.gameplay.registry.Registration.ModItems;
import io.sc3.plethora.mixin.client.LlamaEntityModelAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.Dilation;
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

import java.util.Map;

import static java.util.Map.entry;
import static net.minecraft.client.render.entity.model.EntityModelPartNames.*;

public final class MobNeuralInterfaceRenderer<T extends MobEntity, M extends EntityModel<T>> extends FeatureRenderer<T, M> {
  private static final RenderLayer LAYER = RenderLayer.getEntityCutout(Identifier.of(Plethora.MOD_ID, "textures/models/neural_interface.png"));
  private static final ModelPart VISOR = new NeuralInterfaceModel().head;
  private static final ModelPart MONOCLE = monocle(0);
  private static final ModelPart SIDE_MONOCLE = monocle((float) -Math.PI / 2);
  private static final Placement SHULKER_ANTENNA = new Placement(antenna(), 4, -16, 4);

  private static ModelPart antenna() {
    // Reuse the visor's metal and stretch its red indicator pixel over the tip.
    return new ModelData().getRoot().addChild("antenna", ModelPartBuilder.create()
      .uv(8, 0).cuboid(-2, -1, -2, 4, 1, 4, Dilation.NONE, 2, 2)
      .uv(2, 0).cuboid(-1, -2, -1, 2, 1, 2)
      .uv(24, 2).cuboid(-0.5f, -6, -0.5f, 1, 4, 1, Dilation.NONE, 2, 1)
      .uv(16, 8).cuboid(-1, -8, -1, 2, 2, 2, Dilation.NONE, 8, 4),
      ModelTransform.NONE).createPart(22, 9);
  }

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

  private static final Map<Class<?>, Placement> PLACEMENTS = Map.<Class<?>, Placement>ofEntries(
    entry(PiglinEntityModel.class, new Placement(VISOR, 1, 0, 0)),
    entry(ModelWithHead.class, new Placement(VISOR, 0, 0, 0)),
    entry(HorseEntityModel.class, new Placement(SIDE_MONOCLE, 3, -9.5f, 0.5f)),
    entry(ChickenEntityModel.class, new Placement(MONOCLE, 1, -4, -2)),
    entry(CowEntityModel.class, new Placement(VISOR, 0, 4, -2)),
    entry(PigEntityModel.class, new Placement(VISOR, 0, 4, -4)),
    entry(SheepEntityModel.class, new Placement(VISOR, -1, 2, -2)),
    entry(PolarBearEntityModel.class, new Placement(VISOR, 0, 3.5f, 1)),
    entry(WolfEntityModel.class, new Placement(VISOR, 0, 3, 2)),
    entry(OcelotEntityModel.class, new Placement(MONOCLE, 1.5f, -0.5f, -3)),
    entry(FoxEntityModel.class, new Placement(VISOR, 1, 4.5f, -1)),
    entry(PandaEntityModel.class, new Placement(VISOR, 2.5f, 3, 0)),
    entry(TurtleEntityModel.class, new Placement(VISOR, -1, 4, 1)),
    entry(GoatEntityModel.class, new Placement(SIDE_MONOCLE, 2, -1, -1, NOSE)),
    entry(HoglinEntityModel.class, new Placement(SIDE_MONOCLE, 7, -1, -11)),
    entry(TadpoleEntityModel.class, new Placement(MONOCLE, 0, 0, 0, BODY)),

    entry(CreeperEntityModel.class, new Placement(VISOR, 0, -1, 0, HEAD)),
    entry(IronGolemEntityModel.class, new Placement(VISOR, 0, -2, -1.5f, HEAD)),
    entry(SnowGolemEntityModel.class, new Placement(VISOR, 0, 0, 0, HEAD)),
    entry(BlazeEntityModel.class, new Placement(VISOR, 0, 3, 0, HEAD)),
    entry(SpiderEntityModel.class, new Placement(VISOR, 0, 2, -4, HEAD)),
    entry(CamelEntityModel.class, new Placement(SIDE_MONOCLE, 3.5f, -19, -13, BODY, HEAD)),
    entry(RavagerEntityModel.class, new Placement(VISOR, 4, -5, -10, NECK, HEAD)),
    entry(SnifferEntityModel.class, new Placement(SIDE_MONOCLE, 6.5f, -2, -8, BONE, BODY, HEAD)),
    entry(WardenEntityModel.class, new Placement(VISOR, 4, -5, -1, BONE, BODY, HEAD)),
    entry(ArmadilloEntityModel.class, new Placement(SIDE_MONOCLE, 1.5f, 1, 0, BODY, HEAD, "head_cube")),
    entry(BreezeEntityModel.class, new Placement(VISOR, 0, 0, 0, BODY, HEAD)),
    entry(BatEntityModel.class, new Placement(MONOCLE, 1.5f, 0, -3, HEAD)),
    entry(ParrotEntityModel.class, new Placement(SIDE_MONOCLE, 1, 0, 0, HEAD)),
    entry(AllayEntityModel.class, new Placement(MONOCLE, 1, -2, -2.5f, HEAD)),
    entry(VexEntityModel.class, new Placement(MONOCLE, 1, -2, -2.5f, HEAD)),
    entry(SlimeEntityModel.class, new Placement(VISOR, 0, 23, 0)),
    entry(MagmaCubeEntityModel.class, new Placement(VISOR, 0, 23, 0)),
    entry(SilverfishEntityModel.class, new Placement(MONOCLE, 0, 1, -1, "segment0")),
    entry(EndermiteEntityModel.class, new Placement(MONOCLE, 0, 1, -1, "segment0")),
    entry(GhastEntityModel.class, new Placement(VISOR, 4, 4, -4, BODY)),
    entry(ShulkerEntityModel.class, new Placement(MONOCLE, 1.5f, 3.5f, -3)),
    entry(StriderEntityModel.class, new Placement(VISOR, 4, 3, -4, BODY)),
    entry(PhantomEntityModel.class, new Placement(MONOCLE, 1.5f, -0.5f, -5, BODY, HEAD)),
    entry(FrogEntityModel.class, new Placement(MONOCLE, 2, -2, -7, BODY, HEAD)),
    entry(GuardianEntityModel.class, new Placement(MONOCLE, 0, 16, 0, HEAD, "eye")),
    entry(SquidEntityModel.class, new Placement(VISOR, 2, 3, -2, BODY)),
    entry(DolphinEntityModel.class, new Placement(VISOR, 0, 4, 1, BODY, HEAD)),
    entry(CodEntityModel.class, new Placement(SIDE_MONOCLE, 1, 0, -1.5f, HEAD)),
    entry(SalmonEntityModel.class, new Placement(SIDE_MONOCLE, 1, 0, -1.5f, HEAD)),
    entry(SmallTropicalFishEntityModel.class, new Placement(SIDE_MONOCLE, 1, 0, -1.5f, BODY)),
    entry(LargeTropicalFishEntityModel.class, new Placement(SIDE_MONOCLE, 1, 0, -1.5f, BODY)),
    entry(SmallPufferfishEntityModel.class, new Placement(MONOCLE, 0, -1, -1.5f, BODY)),
    entry(MediumPufferfishEntityModel.class, new Placement(MONOCLE, 1, -2.5f, -2.5f, BODY)),
    entry(LargePufferfishEntityModel.class, new Placement(VISOR, 0, 0, 0, BODY)),
    entry(AxolotlEntityModel.class, new Placement(MONOCLE, 2.5f, -1, -5, HEAD)),
    entry(BeeEntityModel.class, new Placement(VISOR, 0, 3.5f, -1, BODY)),
    entry(LlamaEntityModel.class, new Placement(SIDE_MONOCLE, 4, -13, -4)),
    entry(RabbitEntityModel.class, new Placement(MONOCLE, 1, -1, -4, HEAD))
  );

  private static @Nullable Placement placementFor(@Nullable EntityModel<?> model) {
    if (model == null) return null;

    // Piglins implement ModelWithHead but need their own visor offset.
    if (model instanceof ModelWithHead && !(model instanceof PiglinEntityModel<?>)) {
      return PLACEMENTS.get(ModelWithHead.class);
    }

    for (Class<?> type = model.getClass(); type != null; type = type.getSuperclass()) {
      Placement placement = PLACEMENTS.get(type);
      if (placement != null) return placement;
    }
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
    switch (model) {
      case ModelWithHead headed -> head = headed.getHead();
      case LlamaEntityModel<?> llama -> head = ((LlamaEntityModelAccessor) llama).plethora$getHead();
      case ShulkerEntityModel<?> shulker -> {
        // The lid turns independently of the head and stays visible when the shell closes.
        renderPart(matrices, consumers, light, shulker.getLid(), SHULKER_ANTENNA);
        head = shulker.getHead();
      }
      case AnimalModel<?> animal -> {
        var parts = animal.getHeadParts().iterator();
        if (!parts.hasNext()) parts = animal.getBodyParts().iterator();
        if (!parts.hasNext()) return;
        head = parts.next();
      }
      case SinglePartEntityModel<?> single -> head = single.getPart();
      case null, default -> {
        return;
      }
    }

    renderPart(matrices, consumers, light, head, placement);
  }

  private static void renderPart(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                                 ModelPart head, Placement placement) {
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

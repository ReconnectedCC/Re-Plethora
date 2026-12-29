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
    return switch (model) {
      case PiglinEntityModel<?> ignored -> new Placement(VISOR, 1, 0, 0);
      case ModelWithHead ignored -> new Placement(VISOR, 0, 0, 0);
      case HorseEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 3, -9.5f, 0.5f);
      case ChickenEntityModel<?> ignored -> new Placement(MONOCLE, 1, -4, -2);
      case CowEntityModel<?> ignored -> new Placement(VISOR, 0, 4, -2);
      case PigEntityModel<?> ignored -> new Placement(VISOR, 0, 4, -4);
      case SheepEntityModel<?> ignored -> new Placement(VISOR, -1, 2, -2);
      case PolarBearEntityModel<?> ignored -> new Placement(VISOR, 0, 3.5f, 1);
      case WolfEntityModel<?> ignored -> new Placement(VISOR, 0, 3, 2);
      case OcelotEntityModel<?> ignored -> new Placement(MONOCLE, 1.5f, -0.5f, -3);
      case FoxEntityModel<?> ignored -> new Placement(VISOR, 1, 4.5f, -1);
      case PandaEntityModel<?> ignored -> new Placement(VISOR, 2.5f, 3, 0);
      case TurtleEntityModel<?> ignored -> new Placement(VISOR, -1, 4, 1);
      case GoatEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 2, -1, -1, NOSE);
      case HoglinEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 7, -1, -11);
      case TadpoleEntityModel<?> ignored -> new Placement(MONOCLE, 0, 0, 0, BODY);

      case CreeperEntityModel<?> ignored -> new Placement(VISOR, 0, -1, 0, HEAD);
      case IronGolemEntityModel<?> ignored -> new Placement(VISOR, 0, -2, -1.5f, HEAD);
      case SnowGolemEntityModel<?> ignored -> new Placement(VISOR, 0, 0, 0, HEAD);
      case BlazeEntityModel<?> ignored -> new Placement(VISOR, 0, 3, 0, HEAD);
      case SpiderEntityModel<?> ignored -> new Placement(VISOR, 0, 2, -4, HEAD);
      case CamelEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 3.5f, -19, -13, BODY, HEAD);
      case RavagerEntityModel ignored -> new Placement(VISOR, 4, -5, -10, NECK, HEAD);
      case SnifferEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 6.5f, -2, -8, BONE, BODY, HEAD);
      case WardenEntityModel<?> ignored -> new Placement(VISOR, 4, -5, -1, BONE, BODY, HEAD);
      case ArmadilloEntityModel ignored -> new Placement(SIDE_MONOCLE, 1.5f, 1, 0, BODY, HEAD, "head_cube");
      case BreezeEntityModel<?> ignored -> new Placement(VISOR, 0, 0, 0, BODY, HEAD);
      case BatEntityModel ignored -> new Placement(MONOCLE, 1.5f, 0, -3, HEAD);
      case ParrotEntityModel ignored -> new Placement(SIDE_MONOCLE, 1, 0, 0, HEAD);
      case AllayEntityModel ignored -> new Placement(MONOCLE, 1, -2, -2.5f, HEAD);
      case VexEntityModel ignored -> new Placement(MONOCLE, 1, -2, -2.5f, HEAD);
      case SlimeEntityModel<?> ignored -> new Placement(VISOR, 0, 23, 0);
      case MagmaCubeEntityModel<?> ignored -> new Placement(VISOR, 0, 23, 0);
      case SilverfishEntityModel<?> ignored -> new Placement(MONOCLE, 0, 1, -1, "segment0");
      case EndermiteEntityModel<?> ignored -> new Placement(MONOCLE, 0, 1, -1, "segment0");
      case GhastEntityModel<?> ignored -> new Placement(VISOR, 4, 4, -4, BODY);
      case StriderEntityModel<?> ignored -> new Placement(VISOR, 4, 3, -4, BODY);
      case PhantomEntityModel<?> ignored -> new Placement(MONOCLE, 1.5f, -0.5f, -5, BODY, HEAD);
      case FrogEntityModel<?> ignored -> new Placement(MONOCLE, 2, -2, -7, BODY, HEAD);
      case GuardianEntityModel ignored -> new Placement(MONOCLE, 0, 16, 0, HEAD, "eye");
      case SquidEntityModel<?> ignored -> new Placement(VISOR, 2, 3, -2, BODY);
      case DolphinEntityModel<?> ignored -> new Placement(VISOR, 0, 4, 1, BODY, HEAD);
      case CodEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 1, 0, -1.5f, HEAD);
      case SalmonEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 1, 0, -1.5f, HEAD);
      case SmallTropicalFishEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 1, 0, -1.5f, BODY);
      case LargeTropicalFishEntityModel<?> ignored -> new Placement(SIDE_MONOCLE, 1, 0, -1.5f, BODY);
      case SmallPufferfishEntityModel<?> ignored -> new Placement(MONOCLE, 0, -1, -1.5f, BODY);
      case MediumPufferfishEntityModel<?> ignored -> new Placement(MONOCLE, 1, -2.5f, -2.5f, BODY);
      case LargePufferfishEntityModel<?> ignored -> new Placement(VISOR, 0, 0, 0, BODY);
      case null, default -> null;
    };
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

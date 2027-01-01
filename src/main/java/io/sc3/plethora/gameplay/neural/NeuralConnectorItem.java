package io.sc3.plethora.gameplay.neural;

import dan200.computercraft.shared.computer.core.ServerComputer;
import dev.emi.trinkets.api.SlotReference;
import io.sc3.plethora.gameplay.BaseItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Pair;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;

import static io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_INTERFACE;
import static net.minecraft.entity.EquipmentSlot.HEAD;

public class NeuralConnectorItem extends BaseItem {
    public NeuralConnectorItem(Settings settings) {
        super("neuralConnector", settings);
    }

    @Override
    @Nonnull
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        Optional<Pair<SlotReference, ItemStack>> optNeuralSlotPair = NeuralHelpers.getSlot(player);
        if (optNeuralSlotPair.isEmpty()) return TypedActionResult.fail(stack);
        Pair<SlotReference, ItemStack> slotPair = optNeuralSlotPair.get();

        if (!world.isClient) {
            open(player, player, slotPair.getRight(), slotPair.getLeft());
        }

        return TypedActionResult.success(stack);
    }

    static void open(PlayerEntity player, LivingEntity host, ItemStack stack, @Nullable SlotReference slot) {
        ServerComputer computer = NeuralComputerHandler.getServer(stack, host, slot);
        computer.turnOn();

        // A right-click loop in a program must not keep reopening the interface.
        if (!(player.currentScreenHandler instanceof NeuralInterfaceScreenHandler)) {
            player.openHandledScreen(new NeuralInterfaceScreenFactory(host, stack, computer));
        }
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
      if (!(entity instanceof MobEntity target) || !target.isAlive() || user.isSpectator()) {
        return ActionResult.PASS;
      }

      ItemStack head = target.getEquippedStack(HEAD);
      if (!head.isOf(NEURAL_INTERFACE)) return ActionResult.PASS;

      World world = user.getWorld();
      if (!world.isClient) {
        if (!MobNeuralInterface.canAccess(user, target, head)) return ActionResult.CONSUME;
        open(user, target, head, null);
      }

      return ActionResult.success(world.isClient);
    }
}

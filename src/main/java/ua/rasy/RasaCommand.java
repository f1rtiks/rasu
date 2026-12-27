package ua.rasy;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /rasa — статус; start, cancel, evolve, book; complete — для адміністратора, щоб тестувати ступені. */
@EventBusSubscriber(modid = Rasy.ID)
public final class RasaCommand {
    @SubscribeEvent
    static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rasa")
                .executes(c -> run(c, Quests::showStatus))
                .then(sub("start", Quests::start))
                .then(sub("cancel", Quests::cancel))
                .then(sub("evolve", Quests::evolve))
                .then(sub("book", Quests::giveBook))
                .then(Commands.literal("answer").then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 99))
                        .executes(c -> run(c, p -> ua.rasy.folk.Folks.answer(p, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"))))))
                .then(sub("complete", p -> {
                    if (Quests.quest(p) > 0) Quests.complete(p);
                }).requires(s -> s.hasPermission(2))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> sub(String name, Consumer<ServerPlayer> f) {
        return Commands.literal(name).executes(c -> run(c, f));
    }

    private static int run(CommandContext<CommandSourceStack> c, Consumer<ServerPlayer> f) throws CommandSyntaxException {
        f.accept(c.getSource().getPlayerOrException());
        return 1;
    }

    private RasaCommand() {}
}

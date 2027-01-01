package io.github.drophud;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.drophud.core.DropList.Row;
import io.github.drophud.core.Rarity;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Drops custom items in the real game, reads the HUD and picks them up. */
public final class DropHudGameTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		context.getInput().resizeWindow(1400, 900);
		context.runOnClient(client -> {
			client.options.guiScale().set(3);
			client.resizeGui();
		});

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			world = singleplayer;
			run("gamerule spawn_mobs false");
			run("gamemode survival @a");
			run("forceload add -20 -20 20 20");
			run("forceload add -3 -103 3 -98");
			context.waitTicks(20);
			run("fill -3 99 -103 3 99 -98 minecraft:stone");
			run("fill -20 99 -20 20 99 20 minecraft:stone");
			run("fill -20 100 -20 20 106 20 minecraft:air");
			run("kill @e[type=item]");
			run("tp @a 0.5 100 0.5 0 20");
			context.waitTicks(60);
			check("nothing is shown without drops", shown().isEmpty());
			mob();
			crowd();
			context.runOnClient(client -> DropHudClient.config.everything = true);
			ground();
			settings();
			pickUp();
		}

		context.waitTicks(5);
		check("cleared after leaving", context.computeOnClient(client -> DropHudClient.drops.isEmpty()));
	}

	/** A mob dies and drops its loot, as on the server. */
	private void mob() {
		run("summon zombie 0.5 100 6.5 {NoAI:1b,DeathLootTable:'minecraft:empty',"
				+ "equipment:{mainhand:{id:'minecraft:tripwire_hook',count:1,components:{custom_name:'Sewer Key'}}},"
				+ "drop_chances:{mainhand:2.0f}}");
		context.waitTicks(10);
		check("not shown while the mob holds it", shown().isEmpty());
		run("damage @e[type=zombie,limit=1] 1000 minecraft:player_attack by @p");
		until("the mob's drop shows up", () -> shown().equals(List.of("Sewer Key")));
		run("kill @e[type=item]");
		until("and goes away", () -> shown().isEmpty());
	}

	/** Without setting anything: loot of a mob that is only a model, a pet, an own throw and a teleport. */
	private void crowd() {
		// How MineBounds builds its mobs: nothing here is a mob to the game.
		run("summon interaction 0.5 100 6.5 {width:1f,height:2f,Tags:['model']}");
		run("summon cow 1.5 100 1.5 {NoAI:1b,Tags:['pet']}");
		context.waitTicks(10);
		item(0, 6, "tripwire_hook", 1, "custom_name='Infested Key'");
		until("the drop of a mob that is only a model shows up", () -> shown().equals(List.of("Infested Key")));
		run("kill @e[tag=model]");
		run("give @a feather[custom_name='Thrown Away']");
		context.waitTicks(5);
		context.getInput().pressKey(InputConstants.KEY_Q);
		context.waitTicks(10);
		check("the thrown item is on the ground", context.computeOnClient(client -> !client.level.getEntitiesOfClass(
				net.minecraft.world.entity.item.ItemEntity.class, client.player.getBoundingBox().inflate(20),
				item -> item.getItem().getHoverName().getString().equals("Thrown Away")).isEmpty()));
		check("but not shown, and the drop stays: " + shown(), shown().equals(List.of("Infested Key")));
		context.takeScreenshot("crowd");
		run("kill @e[tag=pet]");
		run("kill @e[type=item]");
		until("nothing is left", () -> shown().isEmpty());
		run("tp @a 0.5 100 -100.5");
		context.waitTicks(60);
		item(0, 6, "feather", 1, "custom_name='Already There'");
		run("summon item 1.5 100 12.5 {Glowing:1b,Item:{id:'minecraft:feather',count:1,components:{custom_name:'Cursed Brooch'}}}");
		run("summon item 2.5 100 12.5 {Glowing:1b,Item:{id:'minecraft:emerald',count:1}}");
		run("tp @a 0.5 100 0.5 0 20");
		context.waitTicks(80);
		check("what lay there on arrival is not shown, but glowing loot always is: " + shown(),
				shown().equals(List.of("Cursed Brooch", "Emerald")));
		run("kill @e[type=item]");
	}

	private void ground() {
		item(-2, 5, "gunpowder", 2, "custom_name={text:'Mystic Ash',color:'light_purple'}");
		item(2, 9, "gunpowder", 3, "custom_name='\uE001 Mystic Ash'");
		item(0, 7, "nether_star", 1, "item_name='Orb of Ascension'");
		item(1, 8, "tripwire_hook", 1, "custom_name='Infested Key'");
		item(-1, 6, "feather", 1, "custom_name='Brand New Drop'");
		item(3, 6, "cobblestone", 5, "damage=0");
		until("four custom drops: " + shown(), () -> shown().size() == 4);
		List<String> now = shown();
		check("both piles of ash share a line, and the unlisted drop is last: " + now,
				now.contains("Mystic Ash x5") && now.getLast().equals("Brand New Drop"));
		check("rarest first: " + rarities(), rarities().stream().sorted(java.util.Comparator.reverseOrder()).toList().equals(rarities())
				&& rarities().getFirst().compareTo(rarities().get(2)) > 0);
		check("the nearest ash is 5 blocks away: " + distance("Mystic Ash"), Math.abs(distance("Mystic Ash") - 5) < 1.2);
		context.takeScreenshot("drops");
	}

	private void settings() {
		command("drophud");
		until("/drophud opens the settings", () -> context.computeOnClient(client -> client.gui.screen() instanceof DropHudScreen));
		context.waitTicks(5);
		context.takeScreenshot("settings");
		int[] from = context.computeOnClient(client -> new int[] {DropHudClient.config.x, DropHudClient.config.y});
		move(from[0] + 5, from[1] + 5);
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		move(from[0] + 65, from[1] - 35);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		int[] to = context.computeOnClient(client -> new int[] {DropHudClient.config.x, DropHudClient.config.y});
		check("dragging moves it: " + to[0] + ", " + to[1], Math.abs(to[0] - from[0] - 60) <= 1 && Math.abs(to[1] - from[1] + 40) <= 1);
		clickButton(1);
		clickButton(1);
		check("the lowest rarity is Rare", context.computeOnClient(client -> DropHudClient.config.lowest == Rarity.RARE));
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitForScreen(null);
		until("only Rare and up is left", () -> !shown().isEmpty() && rarities().stream().allMatch(r -> r.compareTo(Rarity.RARE) >= 0));
		check("ash is hidden: " + shown(), !shown().contains("Mystic Ash x5"));
		check("the settings are saved", context.computeOnClient(client -> DropHudConfig.load().lowest == Rarity.RARE
				&& DropHudConfig.load().x == to[0]));
		context.runOnClient(client -> DropHudClient.config.lowest = Rarity.UNKNOWN);
		command("drophud toggle");
		until("/drophud toggle hides it", () -> shown().isEmpty());
		command("drophud toggle");
		until("and shows it again", () -> shown().size() == 4);
	}

	private void pickUp() {
		run("tp @a 0.5 100 7.5");
		until("the orb is picked up: " + shown(), () -> !shown().contains("Orb of Ascension"));
		run("kill @e[type=item]");
		until("nothing is left", () -> shown().isEmpty());

		for (int i = 0; i < 12; i++) {
			item(i - 6, 15, "paper", 1, "custom_name='Test Drop " + (char) ('A' + i) + "'");
		}

		until("no more than ten lines", () -> shown().size() == 10 && context.computeOnClient(client -> DropHudClient.drops.size() == 12));
		context.takeScreenshot("many-drops");
		run("kill @e[type=item]");
	}

	private void item(int x, int z, String id, int count, String component) {
		run("summon item " + x + ".5 100 " + z + ".5 {PickupDelay:0,Item:{id:'minecraft:" + id + "',count:" + count
				+ ",components:{" + component.replaceFirst("=", ":") + "}}}");
	}

	private List<String> shown() {
		return context.computeOnClient(client -> DropHudRenderer.shown);
	}

	private List<Rarity> rarities() {
		return context.computeOnClient(client -> DropHudClient.drops.stream().map(Row::rarity).toList());
	}

	private double distance(String name) {
		return context.computeOnClient(client -> DropHudClient.drops.stream().filter(row -> row.name().equals(name))
				.findFirst().orElseThrow().distance());
	}

	private void clickButton(int index) {
		double[] at = context.computeOnClient(client -> {
			var button = (net.minecraft.client.gui.components.AbstractWidget) client.gui.screen().children().get(index);
			return new double[] {button.getX() + 20, button.getY() + 10};
		});
		move(at[0], at[1]);
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	private void move(double x, double y) {
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		context.getInput().setCursorPos(x * scale, y * scale);
		context.waitTick();
	}

	/** Typed by the player, in chat. */
	private void command(String text) {
		context.getInput().pressKey(InputConstants.KEY_T);
		context.waitTicks(3);
		context.getInput().typeChars("/" + text);
		context.waitTick();
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(3);
	}

	private void run(String command) {
		world.getServer().runCommand(command);
		context.waitTicks(2);
	}

	private void until(String what, BooleanSupplier done) {
		long end = System.currentTimeMillis() + 15_000;

		while (!done.getAsBoolean() && System.currentTimeMillis() < end) {
			context.waitTick();
		}

		check(what + " " + shown(), done.getAsBoolean());
	}

	private void check(String what, boolean ok) {
		if (!ok) {
			context.takeScreenshot("failed");
			throw new AssertionError(what);
		}

		DropHudClient.LOGGER.info("[test] {} OK", what);
	}
}

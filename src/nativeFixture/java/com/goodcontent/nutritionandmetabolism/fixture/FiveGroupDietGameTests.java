package com.goodcontent.nutritionandmetabolism.fixture;

import com.goodcontent.nutritionandmetabolism.SystemicSalienceMod;
import com.goodcontent.watercollection.api.BeverageEvents;
import com.goodcontent.spicesandseasoning.sauce.SauceComposition;
import com.goodcontent.spicesandseasoning.seasoning.SeasoningNbt;
import com.goodcontent.spicesandseasoning.seasoning.SeasoningDose;
import com.goodcontent.nutritionandmetabolism.metabolism.ConsumableProfiles;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicStateStore;
import com.goodcontent.nutritionandmetabolism.network.MetabolicSyncPacket;
import com.goodcontent.nutritionandmetabolism.nutrition.DietAwardGuard;
import com.goodcontent.nutritionandmetabolism.nutrition.DietBridge;
import com.goodcontent.nutritionandmetabolism.nutrition.NativeDietRoster;
import com.goodcontent.nutritionandmetabolism.nutrition.ServingVectors;
import com.illusivesoulworks.diet.api.DietApi;
import com.illusivesoulworks.diet.api.type.IDietResult;
import com.illusivesoulworks.diet.common.capability.DietCapabilityEventsListener;
import com.illusivesoulworks.diet.common.util.DietValueGenerator;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import com.illusivesoulworks.diet.common.data.group.DietGroups;
import com.illusivesoulworks.diet.common.data.suite.DietSuites;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Real native Diet registry, recipe inheritance, synchronization and persistence. */
@GameTestHolder(SystemicSalienceMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FiveGroupDietGameTests {
    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty")
    public static void actualRegistrySuiteTrackerAndSavedValuesAreExactlyFive(GameTestHelper helper) {
        var player = player(helper);
        verify(helper, player);
        var diet = DietBridge.tracker(player).orElseThrow();
        diet.setValue("fruits", .41f);
        CompoundTag saved = new CompoundTag();
        diet.save(saved);
        helper.assertTrue(saved.getAllKeys().containsAll(NativeDietRoster.GROUPS), "Native save must contain five authoritative values");
        for (String retired : List.of("carbs", "spice", "alcohol", "sugars"))
            helper.assertTrue(!saved.contains(retired), "No persisted retired value: " + retired);
        diet.setValue("fruits", 0);
        diet.load(saved);
        near(helper, diet.getValue("fruits"), .41, "Native Diet save/load maintains Fruit");
        verify(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty")
    public static void nativeIngredientClassificationAndUnambiguousDairySplit(GameTestHelper helper) {
        var player = player(helper);
        var api = DietApi.getInstance();
        var beef = new ItemStack(Items.BEEF);
        var bread = new ItemStack(Items.BREAD);
        var fruit = new ItemStack(Items.APPLE);
        var honey = new ItemStack(Items.HONEY_BOTTLE);
        helper.assertTrue(names(api.get(player, bread)).equals(Set.of("grains")), "Bread gives only Grains");
        near(helper, ConsumableProfiles.servingSugar(player, bread), 0, "Bread cannot cause a sugar rush");
        helper.assertTrue(names(api.get(player, fruit)).equals(Set.of("fruits")), "Native Fruit source");
        helper.assertTrue(ConsumableProfiles.servingSugar(player, honey) > 0, "Honey provides a sugar effect");
        helper.assertTrue(names(api.get(player, beef)).contains("proteins"), "Native Protein source");
        helper.assertTrue(names(api.get(player, new ItemStack(Items.CARROT))).contains("vegetables"), "Vegetable source");
        var ham = item("farmersdelight:honey_glazed_ham");
        var groups = api.getGroups(player, ham).stream().map(g -> g.getName()).collect(Collectors.toSet());
        helper.assertTrue(groups.contains("proteins") && NativeDietRoster.GROUPS.containsAll(groups), "Honey ham food groups " + groups);
        helper.assertTrue(names(api.get(player, ham)).equals(groups), "Overlapping sources give one award per group");
        var cheese = item("brewinandchewin:flaxen_cheese_wedge");
        var captured = new SauceComposition(Map.of("chilli", new SauceComposition.Root(
                new SauceComposition.Fraction(20, 1000), new SauceComposition.Fraction(1, 1))));
        var seasoned = cheese.copy();
        SeasoningNbt.write(seasoned, new SeasoningDose(Map.of(captured.identity(), 50), Map.of(captured.identity(), captured)));
        near(helper, com.goodcontent.spicesandseasoning.api.SpiceApi.resolveUnits(player, seasoned), 1,
                "Real captured 50mB seasoning gives one unit");
        for (var stack : List.of(cheese, seasoned)) {
            var single = api.get(player, stack, 6, .6f);
            var composite = api.get(player, List.of(stack), 6, .6f);
            for (var result : List.of(api.get(player, stack), single, composite)) {
                var gains = ServingVectors.CanonicalServing.fromNative(result).gains();
                helper.assertTrue(gains.keySet().equals(Set.of("dairy")) && gains.get("dairy") > 0,
                        "Plain and seasoned cheese give only Dairy: " + gains);
            }
            helper.assertTrue(single.get().equals(composite.get()), "Delegated API paths agree");
        }
        near(helper, DietBridge.snapshot(player).spice(), 0, "Repeated previews cannot award heat");
        var mixed = ServingVectors.CanonicalServing.fromNative(api.get(player, List.of(cheese, beef), 6, .6f)).gains();
        near(helper, mixed.get("proteins"), mixed.get("dairy"), "Mixed native group membership retains equal shares");
        helper.succeed();
    }

    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty")
    public static void actualUntaggedRecipesAndSyncedDerivedDairyAgree(GameTestHelper helper) {
        var player = player(helper);
        var dairy = item(DietDerivedFixtureItems.DAIRY.toString());
        var mixed = item(DietDerivedFixtureItems.MIXED.toString());
        for (ItemStack output : List.of(dairy, mixed)) {
            helper.assertTrue(DietGroups.getGroups(player.level()).stream().noneMatch(group -> group.contains(output)),
                    "Fixture output must have NO explicit native group tags: " + output);
            helper.assertTrue(DietValueGenerator.getAll().containsKey(output.getItem()), "Native recipe generator must classify " + output);
        }
        helper.assertTrue(DietValueGenerator.getTrail(dairy.getItem()).contains(item("brewinandchewin:flaxen_cheese_wedge").getItem()),
                "Native selected recipe trail must inherit actual cheese");
        helper.assertTrue(DietValueGenerator.getTrail(mixed.getItem()).contains(Items.BEEF), "Mixed trail includes beef");
        var dairyGains = ServingVectors.CanonicalServing.fromNative(DietApi.getInstance().get(player, dairy)).gains();
        helper.assertTrue(dairyGains.keySet().equals(Set.of("dairy")) && dairyGains.get("dairy") > 0, "Derived dairy dose");
        var mixedGains = ServingVectors.CanonicalServing.fromNative(DietApi.getInstance().get(player, mixed)).gains();
        near(helper, mixedGains.get("proteins"), mixedGains.get("dairy"), "Mixed derived recipe retains native equal shares");
        var profile = new CompoundTag();
        MinecraftForge.EVENT_BUS.post(new BeverageEvents.Profile(player, new ItemStack(Items.MILK_BUCKET), profile));
        near(helper, profile.getCompound("diet").getDouble("dairy"), ServingVectors.milk().gains().get("dairy"), "Paid milk");
        var packet = new MetabolicSyncPacket(.1f, .2f, .3f, .4f, dairyGains.get("dairy").floatValue(),
                .01f, .02f, .03f, .2f, .4f, .8f, 1, 0, 1, 2, 3, 4, 5);
        var bytes = new FriendlyByteBuf(Unpooled.buffer());
        try {
            MetabolicSyncPacket.encode(packet, bytes);
            var client = MetabolicSyncPacket.decode(bytes);
            helper.assertTrue(client.equals(packet) && !bytes.isReadable(), "Five groups and effects roundtrip independently");
            near(helper, client.nutrient(4), dairyGains.get("dairy"), "Client Dairy is the native dose, not Alcohol");
        } finally {
            bytes.release();
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty")
    public static void nativeNondeathClonePreservesAllFiveBalances(GameTestHelper helper) {
        nativeClone(helper, false);
    }

    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty")
    public static void nativeFinalDeathCloneResetsAllFiveBalances(GameTestHelper helper) {
        nativeClone(helper, true);
    }

    private static void nativeClone(GameTestHelper helper, boolean death) {
        var original = player(helper);
        var prior = DietBridge.tracker(original).orElseThrow();
        int index = 0;
        for (String group : NativeDietRoster.GROUPS) prior.setValue(group, .30f + .10f * index++);
        Map<String, Float> before = Map.copyOf(prior.getValues());
        helper.assertTrue(before.keySet().equals(NativeDietRoster.GROUPS), "Original owns precisely five native values");
        var replacement = player(helper);
        var next = DietBridge.tracker(replacement).orElseThrow();
        helper.assertTrue(next != prior, "Distinct original and replacement capabilities");
        DietCapabilityEventsListener.playerClone(new PlayerEvent.Clone(replacement, original, death));
        verify(helper, replacement);
        for (String group : NativeDietRoster.GROUPS)
            near(helper, next.getValue(group), death ? 0 : before.get(group), "Native clone " + group);
        CompoundTag saved = new CompoundTag(); next.save(saved);
        helper.assertTrue(saved.getAllKeys().containsAll(NativeDietRoster.GROUPS), "Cloned native persisted value keys remain five");
        helper.succeed();
    }

    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty")
    public static void twoNativePlayersCannotShareFiveBalances(GameTestHelper helper) {
        var first = player(helper); var second = player(helper);
        var left = DietBridge.tracker(first).orElseThrow();
        var right = DietBridge.tracker(second).orElseThrow();
        helper.assertTrue(!first.getUUID().equals(second.getUUID()) && left != right, "Distinct live Diet capabilities");
        Map<String, Float> beforeSecond = Map.copyOf(right.getValues());
        int index = 0;
        for (String group : NativeDietRoster.GROUPS) left.setValue(group, .25f + .12f * index++);
        verify(helper, first); verify(helper, second);
        helper.assertTrue(right.getValues().equals(beforeSecond), "Writing first tracker must not mutate second player");
        left.setValue("fruits", .13f);
        near(helper, DietBridge.snapshot(first).fruits(), .13, "First player's Fruit");
        near(helper, DietBridge.snapshot(second).fruits(), beforeSecond.get("fruits"), "Independent Fruit");
        MetabolicStateStore.get(first).consume(.4, .2, .1);
        var other = DietBridge.snapshot(second);
        near(helper, other.sugar() + other.spice() + other.alcohol(), 0, "Timed effects cannot leak between players");
        helper.succeed();
    }

    @GameTest(templateNamespace = SystemicSalienceMod.MOD_ID, template = "empty", timeoutTicks = 900)
    public static void realReloadCannotResurrectBundledGroups(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = player(helper);
        var tracker = DietBridge.tracker(player).orElseThrow();
        tracker.setValue("fruits", .37f);
        var selected = new ArrayList<>(server.getPackRepository().getSelectedIds());
        awaitReload(helper, server.reloadResources(selected), () -> {
            tracker.initSuite();
            verify(helper, player);
            near(helper, tracker.getValue("fruits"), .37, "Existing native player value survives group/suite reload");
            helper.assertTrue(DietGroups.getGroup(player.level(), "fruits").isPresent(), "Fruit survives reload");
            helper.assertTrue(DietGroups.getGroup(player.level(), "sugars").isEmpty(), "Sugar remains an effect");
            helper.assertTrue(names(DietApi.getInstance().get(player, item(DietDerivedFixtureItems.DAIRY.toString()))).equals(Set.of("dairy")),
                    "Fresh native reload reclassifies dairy-only recipe");
            helper.succeed();
        });
    }

    private static void awaitReload(GameTestHelper helper, java.util.concurrent.CompletableFuture<Void> reload, Runnable assertions) {
        helper.runAfterDelay(1, () -> {
            if (!reload.isDone()) {
                awaitReload(helper, reload, assertions);
                return;
            }
            try { reload.join(); }
            catch (java.util.concurrent.CompletionException | java.util.concurrent.CancellationException failure) {
                helper.fail("Native reload failed: " + (failure.getCause() == null ? failure : failure.getCause()));
                return;
            }
            assertions.run(); // Failures belong to the GameTest callback, not an abandoned future.
        });
    }

    private static void verify(GameTestHelper helper, ServerPlayer player) {
        DietAwardGuard.validate(helper.getLevel().getServer());
        var groups = DietGroups.getGroups(player.level()).stream().map(g -> g.getName()).collect(Collectors.toSet());
        var suite = DietSuites.getSuite(player.level(), "builtin").orElseThrow();
        var tracker = DietBridge.tracker(player).orElseThrow();
        helper.assertTrue(groups.equals(NativeDietRoster.GROUPS), "Actual native registry has exactly five groups: " + groups);
        helper.assertTrue(suite.getGroups().stream().map(g -> g.getName()).collect(Collectors.toSet())
                .equals(NativeDietRoster.GROUPS), "Actual builtin suite has exactly five groups");
        helper.assertTrue(tracker.getValues().keySet().equals(NativeDietRoster.GROUPS),
                "Actual persistent native tracker has exactly five values: " + tracker.getValues().keySet());
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "five-diet-test"));
        DietBridge.tracker(player).orElseThrow().initSuite();
        return player;
    }

    private static Set<String> names(IDietResult result) {
        return result.get().keySet().stream().map(group -> group.getName()).collect(Collectors.toSet());
    }

    private static ItemStack item(String id) {
        var key = new ResourceLocation(id);
        if (!ForgeRegistries.ITEMS.containsKey(key)) throw new AssertionError("Missing required fixture item " + id);
        return new ItemStack(ForgeRegistries.ITEMS.getValue(key));
    }

    private static void near(GameTestHelper helper, double actual, double expected, String label) {
        helper.assertTrue(Math.abs(actual - expected) < .000002,
                label + ": expected " + expected + ", got " + actual);
    }
}

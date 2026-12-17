package com.grahambartley.dogsunleashed.render.costume;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.dogsunleashed.entity.UnleashedDogBreed;
import com.grahambartley.dogsunleashed.render.rig.CubeGeometry;
import com.grahambartley.dogsunleashed.render.rig.LivePose;
import com.grahambartley.dogsunleashed.render.rig.RenderedBounds;
import com.grahambartley.dogsunleashed.render.rig.RigProfile;
import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import com.grahambartley.dogsunleashed.render.rig.RigProfiles;
import com.grahambartley.dogsunleashed.render.rig.ShippedRigs;
import com.grahambartley.dogsunleashed.render.rig.SlotAnchor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.junit.jupiter.params.provider.MethodSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

class CostumePartAnchorTest {

  private static final RigProfiles BUNDLED = new RigProfiles(RigProfiles::openBundled);
  private static final float MAX_GAP = 0.01f / 16.0f;
  private static final List<String> COSTUMES_WITH_HEAD_PARTS =
      List.of("axolotl", "bee", "chicken", "frog", "mooshroom", "spider", "warden");

  static Stream<Arguments> costumesOnRigs() {
    return rigs()
        .flatMap(
            rig -> COSTUMES_WITH_HEAD_PARTS.stream().map(costume -> Arguments.of(rig, costume)));
  }

  static Stream<Arguments> slotsBesidesTheHead() {
    return rigs()
        .flatMap(
            rig ->
                Arrays.stream(Slot.values())
                    .filter(slot -> slot != Slot.HEAD)
                    .map(slot -> Arguments.of(rig, slot)));
  }

  @ParameterizedTest(name = "{1} on {0}")
  @MethodSource("costumesOnRigs")
  @DisplayName("every cube of a costume's head part meets a cube of the dog's head")
  void headPartsTouchTheHead(final UnleashedDogBreed rig, final String costume) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final RigProfile profile = BUNDLED.profileOf(rig);
    final List<CubeGeometry.Bounds> head = RenderedBounds.cubesOf(dog, profile.bonesIn(Slot.HEAD));
    final SlotAnchor anchor = CostumePartAnchor.locate(dog, profile, Slot.HEAD).orElseThrow();
    final Matrix4f partToModel =
        LivePose.of(dog.getBone(anchor.boneName()).orElseThrow())
            .mul(CostumePartFit.partToBone(anchor, rig.renderTransforms().bodyYawOffsetDegrees()));

    final List<Vector3f> contacts = contactsOf(costume);
    assertFalse(contacts.isEmpty());
    for (final Vector3f contact : contacts) {
      final Vector3f drawn = partToModel.transformPosition(new Vector3f(contact));
      final float gap =
          (float) head.stream().mapToDouble(cube -> gapBetween(cube, drawn)).min().orElseThrow();
      assertTrue(gap <= MAX_GAP, contact + " is " + gap * 16.0f + " units off the head");
    }
  }

  @ParameterizedTest(name = "{0} {1}")
  @MethodSource("slotsBesidesTheHead")
  @DisplayName("parts on other slots keep the bounds of the whole slot")
  void otherSlotsKeepTheirAnchor(final UnleashedDogBreed rig, final Slot slot) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final RigProfile profile = BUNDLED.profileOf(rig);

    assertEquals(
        SlotAnchor.locate(dog, profile.bonesIn(slot)),
        CostumePartAnchor.locate(dog, profile, slot));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = UnleashedDogBreed.class,
      names = {"CROSS_BREED", "SHIBA_INU", "DIRE_WOLF"},
      mode = Mode.EXCLUDE)
  @DisplayName("parts on a head made of one cube keep the bounds of the whole slot")
  void singleCubeHeadKeepsItsAnchor(final UnleashedDogBreed rig) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final RigProfile profile = BUNDLED.profileOf(rig);

    assertEquals(
        SlotAnchor.locate(dog, profile.bonesIn(Slot.HEAD)),
        CostumePartAnchor.locate(dog, profile, Slot.HEAD));
  }

  private static Stream<UnleashedDogBreed> rigs() {
    return Arrays.stream(UnleashedDogBreed.values())
        .filter(rig -> rig != UnleashedDogBreed.CROSS_BREED);
  }

  private static List<Vector3f> contactsOf(final String costume) {
    final BakedGeoModel parts = ShippedRigs.modelAt("geo/costume/" + costume + "_costume.geo.json");
    final List<Vector3f> contacts = new ArrayList<>();
    collectContacts(parts.getBone("costume_head").orElseThrow(), contacts);
    return contacts;
  }

  private static void collectContacts(final GeoBone bone, final List<Vector3f> contacts) {
    for (final GeoCube cube : bone.getCubes()) {
      contacts.add(
          CubeGeometry.localBoundsOf(cube)
              .center()
              .max(new Vector3f(-0.5f))
              .min(new Vector3f(0.5f)));
    }
    bone.getChildBones().forEach(child -> collectContacts(child, contacts));
  }

  private static float gapBetween(final CubeGeometry.Bounds cube, final Vector3f point) {
    return new Vector3f(point).max(cube.min()).min(cube.max()).distance(point);
  }
}

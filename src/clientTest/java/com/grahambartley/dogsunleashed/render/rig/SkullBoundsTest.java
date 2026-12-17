package com.grahambartley.dogsunleashed.render.rig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.dogsunleashed.entity.UnleashedDogBreed;
import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import software.bernie.geckolib.cache.object.BakedGeoModel;

class SkullBoundsTest {

  private static final RigProfiles BUNDLED = new RigProfiles(RigProfiles::openBundled);
  private static final float UNITS_PER_BLOCK = 16.0f;
  private static final float TOLERANCE = 1.0e-3f;

  @ParameterizedTest(name = "{0}: {1} wide, {2} tall, {3} deep")
  @CsvSource({
    "BEAGLE, 2.2, 2.2, 2.2",
    "DACHSHUND, 2.0, 2.0, 2.0",
    "GOLDEN_RETRIEVER, 2.6, 2.6, 2.6",
    "SHIBA_INU, 2.0, 2.0, 2.0",
    "DIRE_WOLF, 3.3, 3.3, 3.3"
  })
  @DisplayName("the box is as wide and deep as the skull cube and as tall as the whole head")
  void boxHasTheSkullsSides(
      final UnleashedDogBreed rig, final float width, final float height, final float depth) {
    final CubeGeometry.Bounds skull = SkullBounds.of(model(rig), headBones(rig));
    final Vector3f size = skull.max().sub(skull.min()).mul(UNITS_PER_BLOCK);

    assertPoint(new Vector3f(width, height, depth), size);
    assertEquals(0.0f, skull.center().x, TOLERANCE);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = UnleashedDogBreed.class,
      names = {"CROSS_BREED", "SHIBA_INU", "DIRE_WOLF"},
      mode = Mode.EXCLUDE)
  @DisplayName("a head made of one cube keeps the bounds of the whole head slot")
  void singleCubeHeadKeepsItsSlotBounds(final UnleashedDogBreed rig) {
    final CubeGeometry.Bounds slot = SlotBounds.of(model(rig), headBones(rig));
    final CubeGeometry.Bounds skull = SkullBounds.of(model(rig), headBones(rig));

    assertEquals(slot.min(), skull.min());
    assertEquals(slot.max(), skull.max());
  }

  @Test
  @DisplayName("the husky's tilted head cube is measured as it is drawn")
  void tiltedHeadIsMeasuredAsDrawn() {
    final UnleashedDogBreed rig = UnleashedDogBreed.HUSKY;
    final CubeGeometry.Bounds drawn = RenderedBounds.of(model(rig), headBones(rig));
    final CubeGeometry.Bounds skull = SkullBounds.of(model(rig), headBones(rig));

    assertPoint(drawn.min(), skull.min());
    assertPoint(drawn.max(), skull.max());
  }

  @Test
  @DisplayName("a head whose bones are missing from the model has no bounds")
  void missingBonesHaveNoBounds() {
    assertTrue(SkullBounds.of(model(UnleashedDogBreed.HUSKY), Set.of("no_such_bone")).isEmpty());
  }

  private static BakedGeoModel model(final UnleashedDogBreed rig) {
    return ShippedRigs.model(rig.serializedId());
  }

  private static Set<String> headBones(final UnleashedDogBreed rig) {
    return BUNDLED.profileOf(rig).bonesIn(Slot.HEAD);
  }

  private static void assertPoint(final Vector3f expected, final Vector3f actual) {
    assertEquals(expected.x, actual.x, TOLERANCE);
    assertEquals(expected.y, actual.y, TOLERANCE);
    assertEquals(expected.z, actual.z, TOLERANCE);
  }
}

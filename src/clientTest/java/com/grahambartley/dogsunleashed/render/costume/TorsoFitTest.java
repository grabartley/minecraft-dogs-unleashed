package com.grahambartley.dogsunleashed.render.costume;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.dogsunleashed.entity.UnleashedDogBreed;
import com.grahambartley.dogsunleashed.render.rig.CubeGeometry;
import com.grahambartley.dogsunleashed.render.rig.LivePose;
import com.grahambartley.dogsunleashed.render.rig.RigProfile;
import com.grahambartley.dogsunleashed.render.rig.RigProfiles;
import com.grahambartley.dogsunleashed.render.rig.ShippedRigs;
import org.joml.Matrix4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

class TorsoFitTest {

  private static final RigProfiles BUNDLED = new RigProfiles(RigProfiles::openBundled);
  private static final float UNITS_PER_BLOCK = 16.0f;
  private static final float TOLERANCE = 0.02f;

  @ParameterizedTest(name = "{1} {2} on {0} starts {3} units up")
  @CsvSource({
    "DIRE_WOLF, mooshroom, costume_mushroom_front, 7.95",
    "DIRE_WOLF, mooshroom, costume_mushroom_back, 7.22",
    "DIRE_WOLF, ender_dragon, costume_spike_mid, 7.13",
    "DIRE_WOLF, warden, costume_patch_top_back, 7.13",
    "GOLDEN_RETRIEVER, mooshroom, costume_mushroom_back, 6.7",
    "GOLDEN_RETRIEVER, wither, costume_skull_left, 6.7",
    "GOLDEN_RETRIEVER, wither, costume_skull_right, 6.7",
    "DACHSHUND, mooshroom, costume_mushroom_back, 3.2",
    "BEAGLE, mooshroom, costume_mushroom_back, 4.8",
    "SHIBA_INU, mooshroom, costume_mushroom_back, 4.8"
  })
  @DisplayName("a piece on the back starts at the lowest point of the back under its middle")
  void backPieceStartsOnTheBack(
      final UnleashedDogBreed rig, final String costume, final String piece, final float height) {
    assertEquals(height, drawn(rig, costume, piece).min().y * UNITS_PER_BLOCK, TOLERANCE);
  }

  @ParameterizedTest(name = "{1} {2} on {0} reaches from {3} to {4} units out")
  @CsvSource({
    "DIRE_WOLF, chicken, costume_wing_left, 1.72, 2.448",
    "DIRE_WOLF, chicken, costume_wing_right, 1.72, 2.448",
    "GOLDEN_RETRIEVER, chicken, costume_wing_left, 1.6, 1.8625",
    "DACHSHUND, warden, costume_patch_right_back, 0.9, 1.125",
    "BEAGLE, chicken, costume_wing_left, 1.4, 1.575"
  })
  @DisplayName("a piece on the flank fills the dips under it and clears the bulges")
  void flankPieceFillsTheDips(
      final UnleashedDogBreed rig,
      final String costume,
      final String piece,
      final float inner,
      final float outer) {
    final CubeGeometry.Bounds wing = drawn(rig, costume, piece);
    final float near = Math.min(Math.abs(wing.min().x), Math.abs(wing.max().x));
    final float far = Math.max(Math.abs(wing.min().x), Math.abs(wing.max().x));

    assertEquals(inner, near * UNITS_PER_BLOCK, TOLERANCE);
    assertEquals(outer, far * UNITS_PER_BLOCK, TOLERANCE);
  }

  @ParameterizedTest(name = "{0}: rim at {1}, rim top at {2}")
  @CsvSource({
    "DIRE_WOLF, 7.13, 8.63",
    "BEAGLE, 4.291, 4.82",
    "SHIBA_INU, 4.291, 4.82",
    "DACHSHUND, 2.7875, 3.2"
  })
  @DisplayName("a shell keeps its top and only reaches down further when the back drops away")
  void shellReachesTheLowestPartOfTheBack(
      final UnleashedDogBreed rig, final float rim, final float rimTop) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final GeoBone shell = piece("turtle", "costume_torso");
    final TorsoFit.Seat seat = fit(rig, dog).seatOf(shell);
    final CubeGeometry.Bounds slab = drawnCube(rig, dog, seat, shell, shell.getCubes().get(0));

    assertEquals(rim, slab.min().y * UNITS_PER_BLOCK, TOLERANCE);
    assertEquals(rimTop, slab.max().y * UNITS_PER_BLOCK, TOLERANCE);
  }

  @Test
  @DisplayName("a rig with no torso has no fit")
  void noTorsoNoFit() {
    assertTrue(TorsoFit.of(ShippedRigs.model("husky"), RigProfile.EMPTY, 0.0f).isEmpty());
  }

  private static CubeGeometry.Bounds drawn(
      final UnleashedDogBreed rig, final String costume, final String name) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final GeoBone piece = piece(costume, name);
    final TorsoFit.Seat seat = fit(rig, dog).seatOf(piece);
    final CubeGeometry.Bounds drawn = new CubeGeometry.Bounds();
    for (final GeoCube cube : piece.getCubes()) {
      final CubeGeometry.Bounds box = drawnCube(rig, dog, seat, piece, cube);
      drawn.include(box.min());
      drawn.include(box.max());
    }
    return drawn;
  }

  private static CubeGeometry.Bounds drawnCube(
      final UnleashedDogBreed rig,
      final BakedGeoModel dog,
      final TorsoFit.Seat seat,
      final GeoBone piece,
      final GeoCube cube) {
    final Matrix4f toModel =
        LivePose.of(dog.getBone(seat.anchor().boneName()).orElseThrow())
            .mul(CostumePartFit.partToBone(seat.anchor(), yawOf(rig)))
            .mul(CostumePartFit.thickened(piece, seat.thickness()))
            .mul(LivePose.of(piece));
    final CubeGeometry.Bounds own = CubeGeometry.localBoundsOf(cube);
    final CubeGeometry.Bounds box = new CubeGeometry.Bounds();
    box.include(toModel.transformPosition(own.min()));
    box.include(toModel.transformPosition(own.max()));
    return box;
  }

  private static TorsoFit fit(final UnleashedDogBreed rig, final BakedGeoModel dog) {
    return TorsoFit.of(dog, BUNDLED.profileOf(rig), yawOf(rig)).orElseThrow();
  }

  private static GeoBone piece(final String costume, final String name) {
    return ShippedRigs.modelAt("geo/costume/" + costume + "_costume.geo.json")
        .getBone(name)
        .orElseThrow();
  }

  private static float yawOf(final UnleashedDogBreed rig) {
    return rig.renderTransforms().bodyYawOffsetDegrees();
  }
}

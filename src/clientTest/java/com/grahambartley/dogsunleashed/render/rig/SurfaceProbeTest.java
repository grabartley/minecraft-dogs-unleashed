package com.grahambartley.dogsunleashed.render.rig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.dogsunleashed.entity.UnleashedDogBreed;
import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import com.grahambartley.dogsunleashed.render.rig.SurfaceProbe.Hit;
import com.grahambartley.dogsunleashed.render.rig.SurfaceProbe.Side;
import java.util.List;
import java.util.Optional;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SurfaceProbeTest {

  private static final float UNITS_PER_BLOCK = 16.0f;
  private static final float TOLERANCE = 1.0e-2f;
  private static final List<CubeGeometry.Face> DIRE_WOLF_TORSO =
      SlotBounds.facesIn(
          ShippedRigs.model("direwolf"),
          new RigProfiles(RigProfiles::openBundled)
              .profileOf(UnleashedDogBreed.DIRE_WOLF)
              .bonesIn(Slot.TORSO));

  @ParameterizedTest(name = "{0} at ({1}, {2}, {3}) is {4} on {5}")
  @CsvSource({
    "TOP, 0, 0, -4, 8.63, mane",
    "TOP, 0, 0, -2.5, 7.95, mane",
    "TOP, 0, 0, 0, 7.13, waist",
    "TOP, 0, 0, 4, 7.22, hips",
    "BOTTOM, 0, 0, 0, -4.67, waist",
    "EAST, 0, 6, -4, 2.38, mane",
    "EAST, 0, 6, 0, 1.73, waist",
    "WEST, 0, 6, 0, 1.73, waist",
    "WEST, 0, 6, 4, 1.72, hips"
  })
  @DisplayName("the outermost cube on a side is found at any point along the body")
  void findsTheOutermostCube(
      final Side side,
      final float x,
      final float y,
      final float z,
      final float outward,
      final String bone) {
    final Hit hit = probe(side, x, y, z).orElseThrow();

    assertEquals(outward, hit.outward() * UNITS_PER_BLOCK, TOLERANCE);
    assertEquals(bone, hit.boneName());
  }

  @ParameterizedTest(name = "{0} at ({1}, {2}, {3})")
  @CsvSource({"TOP, 3, 0, 0", "TOP, 0, 0, 9", "EAST, 0, 9, 0", "WEST, 0, 1, 0"})
  @DisplayName("a point beside the body finds nothing")
  void missesBesideTheBody(final Side side, final float x, final float y, final float z) {
    assertTrue(probe(side, x, y, z).isEmpty());
  }

  @Test
  @DisplayName("a point inside a quad is covered and one outside is not")
  void coversInsideOnly() {
    final Vector3f[] square = {
      new Vector3f(0, 0, 0), new Vector3f(1, 0, 0), new Vector3f(1, 0, 1), new Vector3f(0, 0, 1)
    };

    assertTrue(SurfaceProbe.covers(square, 0.5f, 0.5f));
    assertFalse(SurfaceProbe.covers(square, 1.5f, 0.5f));
  }

  private static Optional<Hit> probe(final Side side, final float x, final float y, final float z) {
    return SurfaceProbe.outermost(
        DIRE_WOLF_TORSO, side, new Vector3f(x, y, z).div(UNITS_PER_BLOCK));
  }
}

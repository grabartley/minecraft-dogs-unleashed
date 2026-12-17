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
import java.io.File;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.junit.jupiter.params.provider.MethodSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

class PlacedCostumePieceTest {

  private static final RigProfiles BUNDLED = new RigProfiles(RigProfiles::openBundled);
  private static final String COSTUMES = "/assets/dogs-unleashed/geo/costume";
  private static final float GAP = 0.02f / 16.0f;
  private static final float[] ACROSS = {0.25f, 0.5f, 0.75f};
  private static final int MOST_LINES = 6;
  private static final float OUTLINE = 0.5f;
  private static final float JOINT_NEAR_THE_OUTLINE = 0.4f;

  static Stream<Arguments> costumesOnRigs() throws URISyntaxException {
    final File folder = new File(PlacedCostumePieceTest.class.getResource(COSTUMES).toURI());
    final List<String> costumes =
        Arrays.stream(folder.list()).map(name -> name.replace("_costume.geo.json", "")).toList();
    return rigs().flatMap(rig -> costumes.stream().map(costume -> Arguments.of(rig, costume)));
  }

  @ParameterizedTest(name = "{1} on {0}")
  @MethodSource("costumesOnRigs")
  @DisplayName(
      "every cube that meets the dog's outline has its middle and most of its width on the dog")
  void piecesRestOnTheDog(final UnleashedDogBreed rig, final String costume) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final List<String> floating = new ArrayList<>();
    for (final PlacedCostumePiece placed : place(dog, rig, costume)) {
      final Slot slot = slotOf(placed);
      final List<CubeGeometry.Bounds> body =
          RenderedBounds.cubesOf(dog, BUNDLED.profileOf(rig).bonesIn(slot));
      final Matrix4f toModel =
          LivePose.of(dog.getBone(placed.anchor().boneName()).orElseThrow())
              .mul(
                  CostumePartFit.partToBone(
                      placed.anchor(), rig.renderTransforms().bodyYawOffsetDegrees()))
              .mul(CostumePartFit.thickened(placed.piece(), placed.thickness()));
      collectFloating(placed.piece(), toModel, body, floating);
    }

    assertEquals(List.of(), floating);
  }

  @ParameterizedTest(name = "{0} {1}: {2} moves with {3}")
  @CsvSource({
    "DIRE_WOLF, mooshroom, costume_mushroom_front, mane",
    "DIRE_WOLF, mooshroom, costume_mushroom_back, hips",
    "DIRE_WOLF, bee, costume_wing_left, waist",
    "HUSKY, mooshroom, costume_mushroom_back, belly",
    "DIRE_WOLF, bee, costume_head, head",
    "SHIBA_INU, axolotl, costume_head, head"
  })
  @DisplayName("a piece moves with the bone it rests on")
  void pieceFollowsTheBoneUnderIt(
      final UnleashedDogBreed rig, final String costume, final String piece, final String bone) {
    final List<String> bones =
        place(ShippedRigs.model(rig.serializedId()), rig, costume).stream()
            .filter(placed -> placed.piece().getName().equals(piece))
            .map(placed -> placed.anchor().boneName())
            .toList();

    assertEquals(List.of(bone), bones);
  }

  @ParameterizedTest(name = "{0}: {1} pieces inside {2}")
  @CsvSource({
    "mooshroom, 2, costume_torso",
    "ender_dragon, 5, costume_torso",
    "warden, 6, costume_torso costume_patches",
    "turtle, 1, ''"
  })
  @DisplayName("each group on the body is placed by itself and keeps the groups around it")
  void bodyGroupsArePlacedOneByOne(
      final String costume, final int pieces, final String groupsAroundThem) {
    final UnleashedDogBreed rig = UnleashedDogBreed.BEAGLE;
    final List<PlacedCostumePiece> onTheBody =
        place(ShippedRigs.model(rig.serializedId()), rig, costume).stream()
            .filter(placed -> slotOf(placed) == Slot.TORSO)
            .toList();

    assertEquals(pieces, onTheBody.size());
    for (final PlacedCostumePiece placed : onTheBody) {
      assertEquals(
          groupsAroundThem,
          String.join(" ", placed.groups().stream().map(GeoBone::getName).toList()));
    }
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(value = UnleashedDogBreed.class, names = "CROSS_BREED", mode = Mode.EXCLUDE)
  @DisplayName("parts on the legs keep the bounds of the whole leg")
  void legPartsKeepTheirAnchor(final UnleashedDogBreed rig) {
    final BakedGeoModel dog = ShippedRigs.model(rig.serializedId());
    final List<PlacedCostumePiece> legs =
        place(dog, rig, "spider").stream().filter(placed -> slotOf(placed) != Slot.HEAD).toList();

    assertEquals(4, legs.size());
    for (final PlacedCostumePiece leg : legs) {
      final Set<String> bones = BUNDLED.profileOf(rig).bonesIn(slotOf(leg));
      assertEquals(SlotAnchor.locate(dog, bones).orElseThrow(), leg.anchor());
    }
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(value = UnleashedDogBreed.class, names = "CROSS_BREED", mode = Mode.EXCLUDE)
  @DisplayName("a rig with an empty profile gets no pieces")
  void emptyProfileHasNoPieces(final UnleashedDogBreed rig) {
    assertTrue(
        PlacedCostumePiece.place(
                ShippedRigs.model(rig.serializedId()), RigProfile.EMPTY, parts("bee"), 0.0f)
            .isEmpty());
  }

  private static void collectFloating(
      final GeoBone bone,
      final Matrix4f toModel,
      final List<CubeGeometry.Bounds> body,
      final List<String> floating) {
    final Matrix4f drawn = new Matrix4f(toModel).mul(LivePose.of(bone));
    if (bone.getRotX() != 0 || bone.getRotY() != 0 || bone.getRotZ() != 0) {
      final Vector3f pivot =
          new Vector3f(bone.getPivotX(), bone.getPivotY(), bone.getPivotZ()).div(16.0f);
      final float reach = furthestOut(pivot);
      final Vector3f joint = drawn.transformPosition(pivot);
      if (reach >= JOINT_NEAR_THE_OUTLINE
          && reach <= OUTLINE
          && body.stream().noneMatch(cube -> gap(cube, joint) <= GAP)) {
        floating.add(bone.getName() + " joint at " + joint.mul(16.0f));
      }
    } else {
      final List<CubeGeometry.Bounds> support = new ArrayList<>(body);
      for (final GeoCube cube : bone.getCubes()) {
        final CubeGeometry.Bounds own = CubeGeometry.localBoundsOf(cube);
        final CubeGeometry.Bounds box = drawnBox(own, drawn);
        if (rests(box, own.min().y >= OUTLINE - GAP ? support : body)) {
          support.add(box);
        } else if (furthestOut(nearestToTheMiddle(own)) <= OUTLINE + GAP) {
          floating.add(bone.getName() + " cube " + own.min() + " to " + own.max());
        }
      }
    }
    bone.getChildBones().forEach(child -> collectFloating(child, toModel, body, floating));
  }

  private static Vector3f nearestToTheMiddle(final CubeGeometry.Bounds part) {
    return new Vector3f().max(part.min()).min(part.max());
  }

  private static float furthestOut(final Vector3f point) {
    final Vector3f reach = new Vector3f(point).absolute();
    return reach.get(reach.maxComponent());
  }

  private static CubeGeometry.Bounds drawnBox(
      final CubeGeometry.Bounds part, final Matrix4f drawn) {
    final CubeGeometry.Bounds box = new CubeGeometry.Bounds();
    box.include(drawn.transformPosition(part.min()));
    box.include(drawn.transformPosition(part.max()));
    return box;
  }

  private static boolean rests(
      final CubeGeometry.Bounds box, final List<CubeGeometry.Bounds> support) {
    for (int axis = 0; axis < 3; axis++) {
      if (meets(box, axis, 0.5f, 0.5f, support) && linesMeeting(box, axis, support) >= MOST_LINES) {
        return true;
      }
    }
    return false;
  }

  private static int linesMeeting(
      final CubeGeometry.Bounds box, final int axis, final List<CubeGeometry.Bounds> support) {
    int lines = 0;
    for (final float alongU : ACROSS) {
      for (final float alongV : ACROSS) {
        lines += meets(box, axis, alongU, alongV, support) ? 1 : 0;
      }
    }
    return lines;
  }

  private static boolean meets(
      final CubeGeometry.Bounds box,
      final int axis,
      final float alongU,
      final float alongV,
      final List<CubeGeometry.Bounds> support) {
    final int u = (axis + 1) % 3;
    final int v = (axis + 2) % 3;
    final float atU = between(box, u, alongU);
    final float atV = between(box, v, alongV);
    return support.stream()
        .anyMatch(
            cube ->
                within(cube, u, atU, atU)
                    && within(cube, v, atV, atV)
                    && within(cube, axis, box.min().get(axis), box.max().get(axis)));
  }

  private static float between(final CubeGeometry.Bounds box, final int axis, final float share) {
    return box.min().get(axis) + (box.max().get(axis) - box.min().get(axis)) * share;
  }

  private static boolean within(
      final CubeGeometry.Bounds cube, final int axis, final float from, final float to) {
    return to >= cube.min().get(axis) - GAP && from <= cube.max().get(axis) + GAP;
  }

  private static float gap(final CubeGeometry.Bounds cube, final Vector3f point) {
    return new Vector3f(point).max(cube.min()).min(cube.max()).distance(point);
  }

  private static List<PlacedCostumePiece> place(
      final BakedGeoModel dog, final UnleashedDogBreed rig, final String costume) {
    final List<PlacedCostumePiece> placed =
        PlacedCostumePiece.place(
            dog,
            BUNDLED.profileOf(rig),
            parts(costume),
            rig.renderTransforms().bodyYawOffsetDegrees());
    assertFalse(placed.isEmpty());
    return placed;
  }

  private static BakedGeoModel parts(final String costume) {
    return ShippedRigs.modelAt("geo/costume/" + costume + "_costume.geo.json");
  }

  private static Slot slotOf(final PlacedCostumePiece placed) {
    GeoBone top = placed.piece();
    while (top.getParent() != null) {
      top = top.getParent();
    }
    return RigProfile.slotOf(top.getName().substring("costume_".length())).orElseThrow();
  }

  private static Stream<UnleashedDogBreed> rigs() {
    return Arrays.stream(UnleashedDogBreed.values())
        .filter(rig -> rig != UnleashedDogBreed.CROSS_BREED);
  }
}

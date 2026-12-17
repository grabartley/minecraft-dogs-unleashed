package com.grahambartley.dogsunleashed.render.costume;

import com.grahambartley.dogsunleashed.render.rig.RigProfile;
import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import com.grahambartley.dogsunleashed.render.rig.SkullBounds;
import com.grahambartley.dogsunleashed.render.rig.SlotAnchor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public record PlacedCostumePiece(
    GeoBone piece, List<GeoBone> groups, SlotAnchor anchor, float thickness) {

  private static final String PART_PREFIX = "costume_";

  public PlacedCostumePiece {
    groups = List.copyOf(groups);
  }

  public static List<PlacedCostumePiece> place(
      final BakedGeoModel dog,
      final RigProfile profile,
      final BakedGeoModel parts,
      final float rigYawDegrees) {
    final List<PlacedCostumePiece> placed = new ArrayList<>();
    for (final GeoBone part : parts.topLevelBones()) {
      slotOf(part)
          .ifPresent(slot -> placed.addAll(placeOn(dog, profile, slot, part, rigYawDegrees)));
    }
    return List.copyOf(placed);
  }

  private static List<PlacedCostumePiece> placeOn(
      final BakedGeoModel dog,
      final RigProfile profile,
      final Slot slot,
      final GeoBone part,
      final float rigYawDegrees) {
    final Set<String> bones = profile.bonesIn(slot);
    if (slot == Slot.TORSO) {
      final List<PlacedCostumePiece> pieces = new ArrayList<>();
      TorsoFit.of(dog, profile, rigYawDegrees)
          .ifPresent(torso -> split(part, List.of(), torso::seatOf, pieces));
      return pieces;
    }
    final Optional<SlotAnchor> anchor =
        slot == Slot.HEAD
            ? SlotAnchor.locate(dog, bones, SkullBounds.of(dog, bones))
            : SlotAnchor.locate(dog, bones);
    return anchor
        .map(found -> new PlacedCostumePiece(part, List.of(), found, CostumePartFit.AS_MODELLED))
        .stream()
        .toList();
  }

  private static void split(
      final GeoBone bone,
      final List<GeoBone> groups,
      final Function<GeoBone, TorsoFit.Seat> seatOf,
      final List<PlacedCostumePiece> pieces) {
    if (!bone.getCubes().isEmpty()) {
      final TorsoFit.Seat seat = seatOf.apply(bone);
      pieces.add(new PlacedCostumePiece(bone, groups, seat.anchor(), seat.thickness()));
      return;
    }
    final List<GeoBone> inner = new ArrayList<>(groups);
    inner.add(bone);
    bone.getChildBones().forEach(child -> split(child, inner, seatOf, pieces));
  }

  private static Optional<Slot> slotOf(final GeoBone part) {
    return part.getName().startsWith(PART_PREFIX)
        ? RigProfile.slotOf(part.getName().substring(PART_PREFIX.length()))
        : Optional.empty();
  }
}

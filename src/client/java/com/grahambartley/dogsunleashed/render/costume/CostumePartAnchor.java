package com.grahambartley.dogsunleashed.render.costume;

import com.grahambartley.dogsunleashed.render.rig.RigProfile;
import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import com.grahambartley.dogsunleashed.render.rig.SkullBounds;
import com.grahambartley.dogsunleashed.render.rig.SlotAnchor;
import java.util.Optional;
import java.util.Set;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class CostumePartAnchor {

  private CostumePartAnchor() {}

  public static Optional<SlotAnchor> locate(
      final BakedGeoModel model, final RigProfile profile, final Slot slot) {
    final Set<String> bones = profile.bonesIn(slot);
    return slot == Slot.HEAD
        ? SlotAnchor.locate(model, bones, SkullBounds.of(model, bones))
        : SlotAnchor.locate(model, bones);
  }
}

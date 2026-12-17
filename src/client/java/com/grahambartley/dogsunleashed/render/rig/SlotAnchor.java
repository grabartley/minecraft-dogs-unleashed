package com.grahambartley.dogsunleashed.render.rig;

import java.util.Comparator;
import java.util.Optional;
import java.util.Set;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public record SlotAnchor(
    String boneName, Vector3f centre, Quaternionf restRotation, Vector3f size) {

  private static final float MIN_EXTENT = 1.0e-3f;

  public SlotAnchor {
    centre = new Vector3f(centre);
    restRotation = new Quaternionf(restRotation);
    size = new Vector3f(size);
  }

  public static Optional<SlotAnchor> locate(final BakedGeoModel model, final Set<String> bones) {
    return locate(model, bones, SlotBounds.of(model, bones));
  }

  public static Optional<SlotAnchor> locate(
      final BakedGeoModel model, final Set<String> bones, final CubeGeometry.Bounds bounds) {
    final Optional<GeoBone> anchor =
        bones.stream()
            .map(model::getBone)
            .flatMap(Optional::stream)
            .min(Comparator.comparingInt(SlotAnchor::depthOf).thenComparing(GeoBone::getName));
    if (anchor.isEmpty() || bounds.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(on(anchor.get(), bounds.center(), bounds.max().sub(bounds.min())));
  }

  public static SlotAnchor on(final GeoBone bone, final Vector3f modelCentre, final Vector3f size) {
    final RestPose pose = RestPose.of(bone);
    return new SlotAnchor(
        bone.getName(),
        pose.local(modelCentre),
        pose.rotation(),
        new Vector3f(size).max(new Vector3f(MIN_EXTENT)));
  }

  private static int depthOf(final GeoBone bone) {
    int depth = 0;
    for (GeoBone parent = bone.getParent(); parent != null; parent = parent.getParent()) {
      depth++;
    }
    return depth;
  }

  @Override
  public Vector3f centre() {
    return new Vector3f(this.centre);
  }

  @Override
  public Quaternionf restRotation() {
    return new Quaternionf(this.restRotation);
  }

  @Override
  public Vector3f size() {
    return new Vector3f(this.size);
  }
}

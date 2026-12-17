package com.grahambartley.dogsunleashed.render.rig;

import java.util.List;
import java.util.Set;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

public final class SkullBounds {

  private SkullBounds() {}

  public static CubeGeometry.Bounds of(final BakedGeoModel model, final Set<String> headBones) {
    final CubeGeometry.Bounds head = SlotBounds.of(model, headBones);
    final CubeGeometry.Bounds skull = largestCubeOf(model, headBones);
    if (skull.isEmpty()) {
      return head;
    }
    final Vector3f min = skull.min();
    final Vector3f max = skull.max();
    final CubeGeometry.Bounds bounds = new CubeGeometry.Bounds();
    bounds.include(new Vector3f(min.x, head.min().y, min.z));
    bounds.include(new Vector3f(max.x, head.max().y, max.z));
    return bounds;
  }

  private static CubeGeometry.Bounds largestCubeOf(
      final BakedGeoModel model, final Set<String> headBones) {
    CubeGeometry.Bounds largest = new CubeGeometry.Bounds();
    float largestVolume = 0.0f;
    for (final String name : headBones.stream().sorted().toList()) {
      final GeoBone bone = model.getBone(name).orElse(null);
      if (bone == null) {
        continue;
      }
      final List<GeoCube> cubes = bone.getCubes();
      final List<List<CubeGeometry.Face>> faces = CubeGeometry.facesByCube(bone);
      for (int i = 0; i < cubes.size(); i++) {
        final float volume = volumeOf(cubes.get(i));
        if (volume > largestVolume) {
          largestVolume = volume;
          largest = SlotBounds.boundsOf(faces.get(i));
        }
      }
    }
    return largest;
  }

  private static float volumeOf(final GeoCube cube) {
    final CubeGeometry.Bounds bounds = CubeGeometry.localBoundsOf(cube);
    if (bounds.isEmpty()) {
      return 0.0f;
    }
    final Vector3f size = bounds.max().sub(bounds.min());
    return size.x * size.y * size.z;
  }
}

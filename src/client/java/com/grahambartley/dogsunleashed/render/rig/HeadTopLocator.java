package com.grahambartley.dogsunleashed.render.rig;

import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class HeadTopLocator {

  private static final float EAR_RISE = 0.5f / 16.0f;

  public record HeadTop(
      String boneName,
      Vector3f point,
      Quaternionf restRotation,
      float headWidth,
      Vector3f crown,
      List<RisingEar> risingEars) {

    @Override
    public Vector3f point() {
      return new Vector3f(this.point);
    }

    @Override
    public Quaternionf restRotation() {
      return new Quaternionf(this.restRotation);
    }

    @Override
    public Vector3f crown() {
      return new Vector3f(this.crown);
    }
  }

  public record RisingEar(Set<String> bones, CubeGeometry.Bounds bounds) {}

  private HeadTopLocator() {}

  public static Optional<HeadTop> locate(final BakedGeoModel model, final RigProfile profile) {
    final List<CubeGeometry.Face> faces = SlotBounds.facesIn(model, profile.bonesIn(Slot.HEAD));
    if (faces.isEmpty()) {
      return Optional.empty();
    }
    final CubeGeometry.Bounds head = SlotBounds.boundsOf(faces);
    final Vector3f centre = head.center();
    final Optional<SurfaceProbe.Hit> top =
        SurfaceProbe.outermost(faces, SurfaceProbe.Side.TOP, centre);
    final float topY = top.map(SurfaceProbe.Hit::outward).orElse(head.max().y);
    final String boneName = top.map(SurfaceProbe.Hit::boneName).orElseGet(() -> highestBone(faces));
    final List<RisingEar> risingEars = new ArrayList<>();
    for (final Slot ear : List.of(Slot.EAR_LEFT, Slot.EAR_RIGHT)) {
      final Set<String> bones = Set.copyOf(profile.bonesIn(ear));
      final CubeGeometry.Bounds bounds = SlotBounds.of(model, bones);
      if (!bounds.isEmpty() && bounds.max().y > topY + EAR_RISE) {
        risingEars.add(new RisingEar(bones, bounds));
      }
    }
    final Vector3f crown = new Vector3f(centre.x, topY, centre.z);
    final RestPose pose = RestPose.of(model.getBone(boneName).orElseThrow());
    return Optional.of(
        new HeadTop(
            boneName,
            pose.local(new Vector3f(crown)),
            pose.rotation(),
            head.max().x - head.min().x,
            crown,
            List.copyOf(risingEars)));
  }

  private static String highestBone(final List<CubeGeometry.Face> faces) {
    String best = faces.get(0).boneName();
    float bestY = Float.NEGATIVE_INFINITY;
    for (final CubeGeometry.Face face : faces) {
      for (final Vector3f corner : face.corners()) {
        final float y = face.pose().point(corner).y;
        if (y > bestY) {
          bestY = y;
          best = face.boneName();
        }
      }
    }
    return best;
  }
}

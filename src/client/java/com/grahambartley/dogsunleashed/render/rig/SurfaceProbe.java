package com.grahambartley.dogsunleashed.render.rig;

import java.util.List;
import java.util.Optional;
import org.joml.Vector3f;

public final class SurfaceProbe {

  static final float FACING = 0.3f;

  public enum Side {
    TOP(new Vector3f(0.0f, 1.0f, 0.0f), new Vector3f(1.0f, 0.0f, 0.0f)),
    BOTTOM(new Vector3f(0.0f, -1.0f, 0.0f), new Vector3f(1.0f, 0.0f, 0.0f)),
    EAST(new Vector3f(1.0f, 0.0f, 0.0f), new Vector3f(0.0f, 1.0f, 0.0f)),
    WEST(new Vector3f(-1.0f, 0.0f, 0.0f), new Vector3f(0.0f, 1.0f, 0.0f));

    private final Vector3f outward;
    private final Vector3f across;

    Side(final Vector3f outward, final Vector3f across) {
      this.outward = outward;
      this.across = across;
    }

    public float sign() {
      return this.outward.x + this.outward.y;
    }

    private Vector3f facing(final Vector3f point) {
      return new Vector3f(this.across.dot(point), this.outward.dot(point), point.z);
    }
  }

  public record Hit(String boneName, float outward) {}

  private SurfaceProbe() {}

  public static Optional<Hit> outermost(
      final List<CubeGeometry.Face> faces, final Side side, final Vector3f point) {
    final Vector3f probe = side.facing(point);
    Hit best = null;
    for (final CubeGeometry.Face face : faces) {
      final Vector3f normal = side.facing(face.posedNormal());
      if (normal.y < FACING) {
        continue;
      }
      final Vector3f[] corners = new Vector3f[face.corners().length];
      for (int i = 0; i < corners.length; i++) {
        corners[i] = side.facing(face.pose().point(face.corners()[i]));
      }
      if (!covers(corners, probe.x, probe.z)) {
        continue;
      }
      final Vector3f origin = corners[0];
      final float outward =
          origin.y - (normal.x * (probe.x - origin.x) + normal.z * (probe.z - origin.z)) / normal.y;
      if (best == null || outward > best.outward()) {
        best = new Hit(face.boneName(), outward);
      }
    }
    return Optional.ofNullable(best);
  }

  static boolean covers(final Vector3f[] corners, final float x, final float z) {
    float sign = 0.0f;
    for (int i = 0; i < corners.length; i++) {
      final Vector3f a = corners[i];
      final Vector3f b = corners[(i + 1) % corners.length];
      final float cross = (b.x - a.x) * (z - a.z) - (b.z - a.z) * (x - a.x);
      if (cross == 0.0f) {
        continue;
      }
      if (sign == 0.0f) {
        sign = Math.signum(cross);
      } else if (Math.signum(cross) != sign) {
        return false;
      }
    }
    return sign != 0.0f;
  }
}

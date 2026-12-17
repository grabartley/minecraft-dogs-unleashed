package com.grahambartley.dogsunleashed.render.costume;

import com.grahambartley.dogsunleashed.render.rig.CubeGeometry;
import com.grahambartley.dogsunleashed.render.rig.RigProfile;
import com.grahambartley.dogsunleashed.render.rig.RigProfile.Slot;
import com.grahambartley.dogsunleashed.render.rig.SlotAnchor;
import com.grahambartley.dogsunleashed.render.rig.SlotBounds;
import com.grahambartley.dogsunleashed.render.rig.SurfaceProbe;
import com.grahambartley.dogsunleashed.render.rig.SurfaceProbe.Hit;
import com.grahambartley.dogsunleashed.render.rig.SurfaceProbe.Side;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

final class TorsoFit {

  private static final float MODEL_UNITS_PER_BLOCK = 16.0f;
  private static final float BOX_FACE = 0.5f;
  private static final float ON_FACE = 1.0e-3f;
  private static final float OVERHANG = 0.125f;
  private static final int SAMPLES = 9;
  private static final Comparator<Hit> OUTWARD = Comparator.comparingDouble(Hit::outward);

  record Seat(SlotAnchor anchor, float thickness) {}

  private final BakedGeoModel dog;
  private final List<CubeGeometry.Face> faces;
  private final SlotAnchor wholeTorso;
  private final Vector3f centre;
  private final Vector3f size;
  private final float yaw;

  private TorsoFit(
      final BakedGeoModel dog,
      final List<CubeGeometry.Face> faces,
      final SlotAnchor wholeTorso,
      final float rigYawDegrees) {
    final CubeGeometry.Bounds bounds = SlotBounds.boundsOf(faces);
    this.dog = dog;
    this.faces = faces;
    this.wholeTorso = wholeTorso;
    this.centre = bounds.center();
    this.size = wholeTorso.size();
    this.yaw = (float) Math.toRadians(-rigYawDegrees);
  }

  static Optional<TorsoFit> of(
      final BakedGeoModel dog, final RigProfile profile, final float rigYawDegrees) {
    final List<CubeGeometry.Face> faces = SlotBounds.facesIn(dog, profile.bonesIn(Slot.TORSO));
    return SlotAnchor.locate(dog, profile.bonesIn(Slot.TORSO))
        .map(anchor -> new TorsoFit(dog, faces, anchor, rigYawDegrees));
  }

  Seat seatOf(final GeoBone piece) {
    final Vector3f pivot =
        new Vector3f(piece.getPivotX(), piece.getPivotY(), piece.getPivotZ())
            .div(MODEL_UNITS_PER_BLOCK);
    if (Math.abs(pivot.y - BOX_FACE) < ON_FACE) {
      return this.onTheBack(piece, pivot);
    }
    if (Math.abs(Math.abs(pivot.x) - BOX_FACE) < ON_FACE) {
      return this.onTheFlank(piece, pivot);
    }
    return this.aroundTheBody(piece);
  }

  private Seat onTheBack(final GeoBone piece, final Vector3f pivot) {
    final List<Hit> back = this.alongTheBody(Side.TOP, piece, pivot, 0.0f);
    if (back.isEmpty()) {
      return new Seat(this.wholeTorso, CostumePartFit.AS_MODELLED);
    }
    final Hit lowest = Collections.min(back, OUTWARD);
    return new Seat(
        SlotAnchor.on(
            this.boneOf(lowest),
            new Vector3f(this.centre).add(0.0f, lowest.outward() - this.inModel(pivot).y, 0.0f),
            this.size),
        CostumePartFit.AS_MODELLED);
  }

  private Seat onTheFlank(final GeoBone piece, final Vector3f pivot) {
    final Vector3f drawn = this.inModel(pivot);
    final float drop = this.heightOnBody(pivot) - drawn.y;
    final Side side = drawn.x > this.centre.x ? Side.EAST : Side.WEST;
    final List<Hit> flank = this.alongTheBody(side, piece, pivot, drop);
    if (flank.isEmpty()) {
      return new Seat(this.wholeTorso, CostumePartFit.AS_MODELLED);
    }
    final Hit lowest = Collections.min(flank, OUTWARD);
    final float dip = Collections.max(flank, OUTWARD).outward() - lowest.outward();
    final float thickness = (reachOf(piece) - BOX_FACE) * this.size.x;
    return new Seat(
        SlotAnchor.on(
            this.boneOf(lowest),
            new Vector3f(
                side.sign() * (lowest.outward() - this.size.x * BOX_FACE),
                this.centre.y + drop,
                this.centre.z),
            this.size),
        thickness > 0.0f ? (thickness + dip) / thickness : CostumePartFit.AS_MODELLED);
  }

  private Seat aroundTheBody(final GeoBone piece) {
    final CubeGeometry.Bounds bounds = boundsOf(piece.getCubes());
    final float top = this.centre.y + this.size.y * BOX_FACE;
    final float rim = this.inModel(new Vector3f(0, bounds.min().y, 0)).y;
    final float lowestBack =
        this.hits(
                Side.TOP,
                across(-BOX_FACE, BOX_FACE).map(z -> this.inModel(new Vector3f(0, BOX_FACE, z))))
            .stream()
            .min(OUTWARD)
            .map(Hit::outward)
            .orElse(rim);
    if (rim <= lowestBack || rim >= top) {
      return new Seat(this.wholeTorso, CostumePartFit.AS_MODELLED);
    }
    final float stretch = (top - lowestBack) / (top - rim);
    final Vector3f stretched = new Vector3f(this.size).mul(1.0f, stretch, 1.0f);
    return new Seat(
        SlotAnchor.on(
            this.dog.getBone(this.wholeTorso.boneName()).orElseThrow(),
            new Vector3f(this.centre.x, top - stretched.y * BOX_FACE, this.centre.z),
            stretched),
        CostumePartFit.AS_MODELLED);
  }

  private float heightOnBody(final Vector3f pivot) {
    final Vector3f middle = this.inModel(new Vector3f(0, 0, pivot.z));
    final float top =
        SurfaceProbe.outermost(this.faces, Side.TOP, middle)
            .map(Hit::outward)
            .orElse(this.centre.y + this.size.y * BOX_FACE);
    final float bottom =
        SurfaceProbe.outermost(this.faces, Side.BOTTOM, middle)
            .map(hit -> -hit.outward())
            .orElse(this.centre.y - this.size.y * BOX_FACE);
    return bottom + (top - bottom) * (pivot.y + BOX_FACE);
  }

  private List<Hit> alongTheBody(
      final Side side, final GeoBone piece, final Vector3f pivot, final float lift) {
    final CubeGeometry.Bounds base = baseOf(piece);
    return this.hits(
        side,
        across(base.min().z, base.max().z)
            .map(z -> this.inModel(new Vector3f(pivot.x, pivot.y, z)).add(0.0f, lift, 0.0f)));
  }

  private List<Hit> hits(final Side side, final Stream<Vector3f> points) {
    return points
        .flatMap(point -> SurfaceProbe.outermost(this.faces, side, point).stream())
        .toList();
  }

  private GeoBone boneOf(final Hit hit) {
    return this.dog.getBone(hit.boneName()).orElseThrow();
  }

  private Vector3f inModel(final Vector3f reference) {
    return new Vector3f(reference).rotateY(this.yaw).mul(this.size).add(this.centre);
  }

  private static CubeGeometry.Bounds baseOf(final GeoBone piece) {
    final List<GeoCube> touching =
        piece.getCubes().stream().filter(TorsoFit::touchesTheBox).toList();
    return boundsOf(touching.isEmpty() ? piece.getCubes() : touching);
  }

  private static boolean touchesTheBox(final GeoCube cube) {
    final Vector3f nearest = new Vector3f();
    final CubeGeometry.Bounds bounds = CubeGeometry.localBoundsOf(cube);
    nearest.max(bounds.min()).min(bounds.max()).absolute();
    return nearest.get(nearest.maxComponent()) <= BOX_FACE + ON_FACE;
  }

  private static float reachOf(final GeoBone piece) {
    final CubeGeometry.Bounds bounds = boundsOf(piece.getCubes());
    return Math.max(Math.abs(bounds.min().x), Math.abs(bounds.max().x));
  }

  private static CubeGeometry.Bounds boundsOf(final List<GeoCube> cubes) {
    final CubeGeometry.Bounds bounds = new CubeGeometry.Bounds();
    for (final GeoCube cube : cubes) {
      final CubeGeometry.Bounds own = CubeGeometry.localBoundsOf(cube);
      bounds.include(own.min());
      bounds.include(own.max());
    }
    return bounds;
  }

  private static Stream<Float> across(final float from, final float to) {
    final float trim = (to - from) * OVERHANG;
    final float start = from + trim;
    final float step = (to - from - 2 * trim) / (SAMPLES - 1);
    return IntStream.range(0, SAMPLES).mapToObj(i -> start + step * i);
  }
}

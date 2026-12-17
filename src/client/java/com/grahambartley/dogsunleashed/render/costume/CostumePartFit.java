package com.grahambartley.dogsunleashed.render.costume;

import com.grahambartley.dogsunleashed.render.rig.SlotAnchor;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

public final class CostumePartFit {

  static final float AS_MODELLED = 1.0f;
  private static final float MODEL_UNITS_PER_BLOCK = 16.0f;

  private CostumePartFit() {}

  public static Matrix4f partToBone(final SlotAnchor anchor, final float rigYawDegrees) {
    final Vector3f centre = anchor.centre();
    final Vector3f size = anchor.size();
    return new Matrix4f()
        .translate(centre)
        .rotate(anchor.restRotation().conjugate())
        .scale(size)
        .rotateY((float) Math.toRadians(-rigYawDegrees));
  }

  public static Matrix4f thickened(final GeoBone piece, final float thickness) {
    if (thickness == AS_MODELLED) {
      return new Matrix4f();
    }
    final MatrixStack stack = new MatrixStack();
    RenderUtil.prepMatrixForBone(stack, piece);
    final Matrix4f posed = new Matrix4f(stack.peek().getPositionMatrix());
    final float contact = piece.getPivotX() / MODEL_UNITS_PER_BLOCK;
    return new Matrix4f(posed)
        .translate(contact, 0.0f, 0.0f)
        .scale(thickness, 1.0f, 1.0f)
        .translate(-contact, 0.0f, 0.0f)
        .mul(posed.invert());
  }
}

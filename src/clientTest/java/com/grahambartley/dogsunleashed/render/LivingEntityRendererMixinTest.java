package com.grahambartley.dogsunleashed.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.dogsunleashed.gesture.PatBodyPose;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

@org.junit.jupiter.api.extension.ExtendWith(
    com.grahambartley.dogsunleashed.MinecraftBootstrapExtension.class)
class LivingEntityRendererMixinTest {
  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void onlyRestoresTheCurrentPlayerRender(final boolean secondPlayer)
      throws ReflectiveOperationException {
    final LivingEntityRenderer<LivingEntity, PlayerEntityModel<LivingEntity>> renderer =
        mock(LivingEntityRenderer.class);
    final PlayerEntityModel<LivingEntity> model = mock(PlayerEntityModel.class);
    final java.lang.reflect.Field field = LivingEntityRenderer.class.getDeclaredField("model");
    field.setAccessible(true);
    field.set(renderer, model);
    final MinecraftClient client = mock(MinecraftClient.class);
    final AtomicInteger restored = new AtomicInteger();
    try (final MockedStatic<MinecraftClient> minecraft = mockStatic(MinecraftClient.class);
        final MockedStatic<PatBodyPose> poses = mockStatic(PatBodyPose.class)) {
      minecraft.when(MinecraftClient::getInstance).thenReturn(client);
      final PlayerEntity patter = mock(PlayerEntity.class);
      for (final LivingEntity entity :
          new LivingEntity[] {
            patter, secondPlayer ? mock(PlayerEntity.class) : mock(LivingEntity.class)
          }) {
        when(entity.getName()).thenReturn(net.minecraft.text.Text.literal("Alex"));
        when(entity.isSpectator()).thenReturn(true);
        final MatrixStack matrices = new MatrixStack();
        final VertexConsumerProvider consumers = mock(VertexConsumerProvider.class);
        final Runnable restore =
            entity != patter && secondPlayer ? () -> {} : restored::incrementAndGet;
        poses.when(() -> PatBodyPose.applyTo(model, entity, 0f)).thenReturn(restore);
        doCallRealMethod().when(renderer).render(entity, 0, 0, matrices, consumers, 0);
        renderer.render(entity, 0, 0, matrices, consumers, 0);
        assertEquals(1, restored.get());
      }
    }
  }
}

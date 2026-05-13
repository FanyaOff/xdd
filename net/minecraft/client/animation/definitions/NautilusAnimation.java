package net.minecraft.client.animation.definitions;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import org.joml.Vector3fc;

public class NautilusAnimation {
  public static final AnimationDefinition SWIMMING = AnimationDefinition.Builder.withLength(1.0F).looping()
    .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.SCALE, new Keyframe[] { new Keyframe(0.0F, (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.5F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.2000000476837158D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.75F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 0.8999999761581421D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.875F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(1.0F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR) })).addAnimation("upper_mouth", new AnimationChannel(AnimationChannel.Targets.ROTATION, new Keyframe[] { new Keyframe(0.0F, (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.5F, 
            (Vector3fc)KeyframeAnimations.degreeVec(30.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.75F, 
            (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.875F, 
            (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(1.0F, 
            (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR) })).addAnimation("upper_mouth", new AnimationChannel(AnimationChannel.Targets.SCALE, new Keyframe[] { new Keyframe(0.0F, (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.5F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.399999976158142D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.75F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 0.8999999761581421D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.875F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(1.0F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR) })).addAnimation("inner_mouth", new AnimationChannel(AnimationChannel.Targets.SCALE, new Keyframe[] { new Keyframe(0.0F, (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.5F, 
            (Vector3fc)KeyframeAnimations.scaleVec(0.800000011920929D, 0.800000011920929D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.75F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 0.8999999761581421D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.875F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(1.0F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR) })).addAnimation("lower_mouth", new AnimationChannel(AnimationChannel.Targets.ROTATION, new Keyframe[] { new Keyframe(0.0F, (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.5F, 
            (Vector3fc)KeyframeAnimations.degreeVec(-30.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.75F, 
            (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.875F, 
            (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR), new Keyframe(1.0F, 
            (Vector3fc)KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR) })).addAnimation("lower_mouth", new AnimationChannel(AnimationChannel.Targets.SCALE, new Keyframe[] { new Keyframe(0.0F, (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.5F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.399999976158142D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.75F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 0.8999999761581421D), AnimationChannel.Interpolations.LINEAR), new Keyframe(0.875F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR), new Keyframe(1.0F, 
            (Vector3fc)KeyframeAnimations.scaleVec(1.0D, 1.0D, 1.0D), AnimationChannel.Interpolations.LINEAR) })).build();
}

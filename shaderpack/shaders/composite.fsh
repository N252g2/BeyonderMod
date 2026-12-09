#version 120
// Fog over Tingen, then the bright pass for bloom.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA16F;
*/

uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjectionInverse;
uniform vec3 fogColor;
uniform float fogStart;
uniform float fogEnd;
uniform float sunAngle;
uniform float rainStrength;
uniform int isEyeInWater;

#ifdef DISTANT_HORIZONS
// Distant Horizons draws its LODs with a depth buffer of its own.
uniform sampler2D dhDepthTex0;
uniform mat4 dhProjectionInverse;
uniform float dhFarPlane;
#endif
#ifdef VOXY
// Voxy's LODs keep their depth to themselves (voxy.json) and fog themselves (voxy_opaque.glsl),
// so here they read as sky; only the fog distances move out to match theirs.
uniform int vxRenderDistance;
#endif

varying vec2 texcoord;

void main() {
    vec3 color = texture2D(colortex0, texcoord).rgb;
    float depth = texture2D(depthtex0, texcoord).r;

    bool solid = depth < 1.0;
    vec4 viewPos = gbufferProjectionInverse * vec4(vec3(texcoord, depth) * 2.0 - 1.0, 1.0);
    float fogNear = fogStart;
    float fogFar = fogEnd;
#ifdef DISTANT_HORIZONS
    if (!solid) {
        float dhDepth = texture2D(dhDepthTex0, texcoord).r;
        if (dhDepth < 1.0) {
            solid = true;
            viewPos = dhProjectionInverse * vec4(vec3(texcoord, dhDepth) * 2.0 - 1.0, 1.0);
        }
    }
    // With LODs out to the horizon, the hard fog wall moves out to their edge; the haze below
    // still swallows the distance, more so at night.
    fogFar = max(fogEnd, dhFarPlane * 0.5);
    fogNear = fogFar * 0.7;
#endif
#ifdef VOXY
    fogFar = max(fogEnd, float(vxRenderDistance) * 16.0 * 0.5);
    fogNear = fogFar * 0.7;
#endif

    if (solid) {
        float dist = length(viewPos.xyz / viewPos.w);
        float night = 1.0 - dayFactor(sunAngle);

        // The game's own fog distances (the Beyonder mod pulls them in at night)...
        float linearFog = clamp((dist - fogNear) / max(fogFar - fogNear, 1.0), 0.0, 1.0);
        // ...plus a coal-smoke haze that thickens at night and in rain.
        float density = mix(0.004, 0.011, night) * (1.0 + rainStrength) * FOG_DENSITY;
#if defined(DISTANT_HORIZONS) || defined(VOXY)
        density *= 0.5; // thin enough by day to see the skyline the LODs draw
#endif
        float haze = 1.0 - exp(-dist * density);
        float fog = 1.0 - (1.0 - linearFog * linearFog) * (1.0 - haze);

        vec3 fogLinear = toLinear(fogColor);
        if (isEyeInWater == 1) {
            fogLinear = vec3(0.010, 0.030, 0.034);
            fog = 1.0 - exp(-dist * 0.08);
        }
        color = mix(color, fogLinear, clamp(fog, 0.0, 1.0));
    }

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(color, 1.0);
    gl_FragData[1] = vec4(max(color - vec3(BLOOM_THRESHOLD), vec3(0.0)), 1.0);
}

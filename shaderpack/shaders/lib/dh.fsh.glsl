// Fragment stage for Distant Horizons LODs: the same hazy sun, red moonlight and gaslight as
// near terrain (lib/lit.fsh.glsl), without shadows (LODs lie far beyond the shadow map).
// LODs have a depth buffer of their own, so nothing stops them painting over the real world:
// they give way wherever a real block is already drawn (some LOD passes, like distant water,
// come after the world's), and fade out inside the normal render distance.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

uniform float sunAngle;
uniform float frameTimeCounter;
uniform float rainStrength;
uniform float nightVision;
uniform float far;
uniform float viewWidth;
uniform float viewHeight;
uniform int moonPhase;
uniform sampler2D depthtex0; // the real world's depth, not the LODs'

varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewPos;
varying float NdotL;

void main() {
    // A real block is already drawn here (a wall, a roof, the ground nearby): it is in front.
    if (texture2D(depthtex0, gl_FragCoord.xy / vec2(viewWidth, viewHeight)).r < 1.0) discard;

    // Hand over to the real chunks inside the vanilla render distance, with a dithered seam.
    float dist = length(viewPos);
    float handover = smoothstep(far * 0.75, far * 0.9, dist);
    if (handover < hash12(gl_FragCoord.xy)) discard;

    vec4 albedo = glcolor;
    vec3 base = toLinear(albedo.rgb);
    float day = dayFactor(sunAngle);
    float sky = lmcoord.y;
    float block = lmcoord.x;

    vec3 sunColor = vec3(1.00, 0.90, 0.78) * 1.6;
    vec3 moonColor = vec3(0.60, 0.14, 0.13) * (moonPhase == 0 ? 0.75 : 0.45);
    vec3 directColor = mix(moonColor, sunColor, day) * (1.0 - rainStrength * 0.7);
    vec3 ambientColor = mix(vec3(0.030, 0.034, 0.060), vec3(0.42, 0.47, 0.56), day) * (1.0 - rainStrength * 0.3);

    float skyMask = smoothstep(0.05, 0.40, sky);
    vec3 direct = directColor * max(NdotL, 0.0) * skyMask;
    vec3 ambient = ambientColor * sky * sky + vec3(0.018, 0.018, 0.024);

    float t = frameTimeCounter;
    float flicker = 1.0 - GASLIGHT_FLICKER * (0.5 + 0.5 * sin(t * 11.0 + sin(t * 3.7) * 2.0));
    vec3 gas = vec3(1.00, 0.58, 0.26) * pow(block, 2.4) * 2.2 * flicker;

    vec3 color = base * (ambient + gas + direct + vec3(nightVision * 0.5));

#ifdef WATER
    color = mix(color, vec3(0.010, 0.022, 0.024) + color * 0.4, 0.35);
    albedo.a = max(albedo.a, 0.55);
#endif

    /* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(color, albedo.a);
}

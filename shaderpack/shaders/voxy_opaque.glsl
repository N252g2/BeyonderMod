// Beyonder Shaders: Voxy's far-off LODs (land and buildings past the render distance), solid parts.
// Voxy pastes this into its own fragment shader (GLSL 460) and calls voxy_emitFragment; the uniforms
// named in voxy.json are declared for us. Lit like lib/dh.fsh.glsl and fogged here, because voxy.json
// keeps the LODs' depth out of the world's (so composite.fsh sees them as sky and leaves them be).
layout(location = 0) out vec4 bsColour;

const float BS_FOG_DENSITY = 1.0;   // lib/settings.glsl's default (patches can't include it)
const float BS_GASLIGHT_FLICKER = 0.04;

vec3 bsToLinear(vec3 c) {
    return pow(max(c, vec3(0.0)), vec3(2.2));
}

float bsDay(float angle) {
    return smoothstep(-0.06, 0.12, sin(angle * 6.2831853));
}

// The same light as near terrain (lib/lit.fsh.glsl) without shadows, then the same fog as
// composite.fsh uses with LODs, worked out here from the LOD's own depth.
vec3 bsShade(VoxyFragmentParameters p, vec3 base) {
    uint face = p.face;
    vec3 normal = vec3(uint((face >> 1) == 2u), uint((face >> 1) == 0u), uint((face >> 1) == 1u)) * (float(int(face) & 1) * 2.0 - 1.0);
    float NdotL = dot(normalize(mat3(gbufferModelView) * normal), normalize(shadowLightPosition));
    vec2 lm = clamp((p.lightMap - vec2(0.5 / 16.0)) * (16.0 / 15.0), 0.0, 1.0);
    float block = lm.x;
    float sky = lm.y;

    float day = bsDay(sunAngle);
    vec3 sunColor = vec3(1.00, 0.90, 0.78) * 1.6;
    vec3 moonColor = vec3(0.60, 0.14, 0.13) * (moonPhase == 0 ? 0.75 : 0.45);
    vec3 directColor = mix(moonColor, sunColor, day) * (1.0 - rainStrength * 0.7);
    vec3 ambientColor = mix(vec3(0.030, 0.034, 0.060), vec3(0.42, 0.47, 0.56), day) * (1.0 - rainStrength * 0.3);
    float skyMask = smoothstep(0.05, 0.40, sky);
    vec3 direct = directColor * max(NdotL, 0.0) * skyMask;
    vec3 ambient = ambientColor * sky * sky + vec3(0.018, 0.018, 0.024);
    float t = frameTimeCounter;
    float flicker = 1.0 - BS_GASLIGHT_FLICKER * (0.5 + 0.5 * sin(t * 11.0 + sin(t * 3.7) * 2.0));
    vec3 gas = vec3(1.00, 0.58, 0.26) * pow(block, 2.4) * 2.2 * flicker;
    vec3 color = base * (ambient + gas + direct + vec3(nightVision * 0.5));

    vec3 ndc = vec3(gl_FragCoord.xy / vec2(viewWidth, viewHeight), gl_FragCoord.z) * 2.0 - 1.0;
    vec4 view = vxProjInv * vec4(ndc, 1.0);
    float dist = length(view.xyz / view.w);
    float fogFar = max(fogEnd, float(vxRenderDistance) * 16.0 * 0.5);
    float fogNear = fogFar * 0.7;
    float linearFog = clamp((dist - fogNear) / max(fogFar - fogNear, 1.0), 0.0, 1.0);
    float density = mix(0.004, 0.011, 1.0 - day) * (1.0 + rainStrength) * BS_FOG_DENSITY * 0.5;
    float haze = 1.0 - exp(-dist * density);
    float fog = 1.0 - (1.0 - linearFog * linearFog) * (1.0 - haze);
    return mix(color, bsToLinear(fogColor), clamp(fog, 0.0, 1.0));
}

void voxy_emitFragment(VoxyFragmentParameters p) {
    vec4 albedo = p.sampledColour * p.tinting;
    bsColour = vec4(bsShade(p, bsToLinear(albedo.rgb)), 1.0);
}

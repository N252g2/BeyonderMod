// Vertex stage for Distant Horizons LODs (dh_terrain, dh_water). LODs carry a colour per vertex
// instead of a texture, a lightmap and a normal; Iris hands them over in the usual gl_ inputs.
#include "/lib/common.glsl"

uniform vec3 shadowLightPosition;

varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewPos;
varying float NdotL;

void main() {
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    lmcoord = clamp(lmcoord * (33.05 / 32.0) - (1.05 / 32.0), 0.0, 1.0);
    glcolor = gl_Color;

    vec4 view = gl_ModelViewMatrix * gl_Vertex;
    viewPos = view.xyz;
    vec3 normal = normalize(gl_NormalMatrix * gl_Normal);
    NdotL = dot(normal, normalize(shadowLightPosition));

    gl_Position = gl_ProjectionMatrix * view;
}

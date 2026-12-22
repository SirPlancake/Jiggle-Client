#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 surface;
layout(location = 1) out vec2 texCoord;
layout(location = 2) out float phase;
layout(location = 3) out float opacity;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    float aspect = abs(ProjMat[1][1] / ProjMat[0][0]);
    surface = gl_Position.xy * vec2(aspect, 1.0);

    texCoord = UV0;
    phase = dot(floor(Color.rgb * 255.0 + 0.5), vec3(65536.0, 256.0, 1.0)) / 16777215.0 * 6.28318530718;
    opacity = Color.a;
}
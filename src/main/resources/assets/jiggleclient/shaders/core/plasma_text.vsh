#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 surface;
out vec2 texCoord;
out float phase;
out float opacity;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    float aspect = abs(ProjMat[1][1] / ProjMat[0][0]);
    surface = gl_Position.xy * vec2(aspect, 1.0);

    texCoord = UV0;
    phase = dot(floor(Color.rgb * 255.0 + 0.5), vec3(65536.0, 256.0, 1.0)) / 16777215.0 * 6.28318530718;
    opacity = Color.a;
}

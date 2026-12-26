#version 300 es
precision highp float;
in vec2 vUv;
uniform sampler2D uSource;
uniform mat3 uMap;
out vec4 result;

void main() {
    result = vec4(texture(uSource, (uMap * vec3(vUv, 1.0)).xy).rgb, 1.0);
}

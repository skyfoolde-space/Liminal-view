#version 300 es
#extension GL_OES_EGL_image_external_essl3 : require
precision highp float;
in vec2 vUv;
uniform highp samplerExternalOES uSource;
uniform mat3 uMap;
out vec4 result;

void main() {
    result = vec4(texture(uSource, (uMap * vec3(vUv, 1.0)).xy).rgb, 1.0);
}

#!/usr/bin/env python3
"""Draw synthetic ramps and fields on Mesa GLES3. No camera or calibration claims."""
import ctypes as c
from pathlib import Path
import numpy as np

SRC = Path(__file__).resolve().parents[2] / "render-gl/src/main/assets/shaders"
egl = c.CDLL("libEGL.so.1")
gl = c.CDLL("libGL.so.1")
P, I, F, S = c.c_void_p, c.c_int, c.c_float, c.c_char_p
W, H = 256, 128
TEX, RGBA, BYTE = 0x0DE1, 0x1908, 0x1401


def egl_call(name, result, *args):
    fn = getattr(egl, "egl" + name)
    fn.restype = result
    value = fn(*args)
    assert value, (name, hex(egl.eglGetError()))
    return P(value) if result == P else value


def initialize():
    display = egl_call("GetPlatformDisplay", P, 0x31DD, None, None)  # Mesa surfaceless
    egl_call("Initialize", I, display, None, None)
    egl_call("BindAPI", I, 0x30A0)
    attrs = (I * 13)(0x3033, 1, 0x3040, 64, 0x3024, 8, 0x3023, 8, 0x3022, 8, 0x3021, 8, 0x3038)
    config, count = P(), I()
    egl_call("ChooseConfig", I, display, attrs, c.byref(config), 1, c.byref(count))
    assert count.value
    surf = egl_call("CreatePbufferSurface", P, display, config, (I * 5)(0x3057, W, 0x3056, H, 0x3038))
    ctx = egl_call("CreateContext", P, display, config, None, (I * 3)(0x3098, 3, 0x3038))
    egl_call("MakeCurrent", I, display, surf, surf, ctx)
    gl.glGetString.restype = S
    print(gl.glGetString(0x1F02).decode(), gl.glGetString(0x1F01).decode())


def program(fragment):
    prog = gl.glCreateProgram()
    status, log = I(), c.create_string_buffer(4096)
    for name, kind in (("screen.vert", 0x8B31), (fragment + ".frag", 0x8B30)):
        code = S((SRC / name).read_bytes())
        shader = gl.glCreateShader(kind)
        gl.glShaderSource(shader, 1, c.byref(code), None)
        gl.glCompileShader(shader)
        gl.glGetShaderiv(shader, 0x8B81, c.byref(status))
        gl.glGetShaderInfoLog(shader, len(log), None, log)
        assert status.value, (name, log.value)
        gl.glAttachShader(prog, shader)
    gl.glLinkProgram(prog)
    gl.glGetProgramiv(prog, 0x8B82, c.byref(status))
    gl.glGetProgramInfoLog(prog, len(log), None, log)
    assert status.value, (fragment, log.value)
    return prog


def field(level):
    out = np.full((H, W, 4), level, np.uint8)
    out[..., 3] = 255
    return out


def draw(prog, textures, **uniforms):
    gl.glUseProgram(prog)
    ids = (I * len(textures))()
    gl.glGenTextures(len(ids), ids)
    for i, (name, data) in enumerate(textures.items()):
        gl.glActiveTexture(0x84C0 + i)
        gl.glBindTexture(TEX, ids[i])
        for param in (0x2802, 0x2803):
            gl.glTexParameteri(TEX, param, 0x812F)
        gl.glTexParameteri(TEX, 0x2801, 0x2703)
        gl.glTexImage2D(TEX, 0, 0x8058, W, H, 0, RGBA, BYTE, P(data.ctypes.data))
        gl.glGenerateMipmap(TEX)
        gl.glUniform1i(gl.glGetUniformLocation(prog, name.encode()), i)
    for name, values in uniforms.items():
        index = gl.glGetUniformLocation(prog, name.encode())
        assert index >= 0, name
        if len(values) == 9:
            gl.glUniformMatrix3fv(index, 1, 0, (F * 9)(*values))
        else:
            getattr(gl, f"glUniform{len(values)}f")(index, *(F(v) for v in values))
    gl.glDrawArrays(4, 0, 3)
    pixels = field(0)
    gl.glReadPixels(0, 0, W, H, RGBA, BYTE, P(pixels.ctypes.data))
    assert gl.glGetError() == 0
    gl.glDeleteTextures(len(ids), ids)
    return pixels


def check():
    initialize()
    programs = {name: program(name) for name in ("external", "bitmap", "sensor", "medium", "present")}
    chart = field(60)
    chart[:, W//2:, :3] = 205
    src = draw(programs["bitmap"], {"uSource": chart}, uMap=[-1,0,0, 0,1,0, 1,0,1])
    assert np.array_equal(src, chart[:, ::-1])
    sensor = programs["sensor"]
    raw = {"uSource": chart, "uLast": chart}
    quiet = draw(sensor, raw, uSize=[W,H], uGrain=[0,0,W,0])
    assert np.abs(quiet.astype(float) - chart).max() <= 1
    args = dict(uSize=[W,H], uGrain=[.9,.15,W,0], uTime=[12,33,0,0])
    noisy = draw(sensor, raw, **args)
    assert np.array_equal(noisy, draw(sensor, raw, **args))
    diff = noisy[..., 0].astype(float) - chart[..., 0]
    dark, bright = diff[:, :W//2].std(), diff[:, W//2:].std()
    assert dark > bright * 1.5 > 1, (dark, bright)
    args["uTime"][0] += 1
    assert not np.array_equal(noisy, draw(sensor, raw, **args))
    args["uGrain"][3] = 1
    film = draw(sensor, raw, **args)
    assert not np.array_equal(film, noisy)
    medium = programs["medium"]
    inputs = {"uSource": chart, "uHistory": field(0), "uMark": field(0)}
    intact = dict(uSize=[W,H], uSignal=[0,0,W,0], uDigital=[0,0,W,0])
    pristine = draw(medium, inputs, **intact)
    assert np.array_equal(pristine, chart)
    motion = draw(medium, inputs, uField=[1,1], **intact)
    assert abs(int(motion[0,0,0]) - int(motion[1,0,0])) > 20
    broken = draw(medium, inputs, uTape=[.9,.8,.9,.7], **intact)
    assert not np.array_equal(broken, chart)
    print(f"PASS 5 programs, transforms, identity, seeded grain, shadow noise {dark:.2f} vs {bright:.2f}, film, fields, tape")


if __name__ == "__main__":
    check()

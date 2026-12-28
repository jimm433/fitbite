"""用 Blender 做出毛氈、毛線與編織質感的裝扮圖，輸出到 core/mascot 的 drawable-nodpi/outfit_*.webp。

需要 bpy、numpy、pillow。用法：
  python3 tools/mascot/outfit_art.py              # 全部重做
  python3 tools/mascot/outfit_art.py hat_beanie   # 只做指定的幾件
帽子以帽口半徑 1、帽口中心在原點建模，每頂輸出正面與朝左（_side）兩張；
圖片寬高對應 VIEW 個單位，帽口中心在圖的 (0.5, HAT_BASE)。道具底部在 PROP_BASE。
"""
import math
import os
import sys
import tempfile

import bpy
import numpy as np
from mathutils import Matrix, Vector
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.environ.get('OUTFIT_OUT', os.path.join(ROOT, 'core/mascot/src/main/res/drawable-nodpi'))
VIEW = 3.6
HAT_BASE = 0.78
PROP_BASE = 0.94
SIZE = {'hat': 224, 'prop': 224}
PITCH = math.radians(13)   # 鏡頭稍微由上往下看，和角色原圖的皇冠一致
SIDE = math.radians(-26)   # 角色朝左時帽子一起轉
TAU = 2 * math.pi


def rgb(code):
    c = [int(code[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    return tuple(x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4 for x in c) + (1,)


def material(code, rough=.95, metal=0., mottle=.12, scale=9.):
    """布料：顏色帶一點不均勻的深淺。"""
    m = bpy.data.materials.new(code)
    m.use_nodes = True
    n, l = m.node_tree.nodes, m.node_tree.links
    b = n['Principled BSDF']
    b.inputs['Roughness'].default_value = rough
    b.inputs['Metallic'].default_value = metal
    c = rgb(code)
    # 絨毛會互相遮光變暗，補一點自己的顏色才會和角色一樣柔和。
    b.inputs['Emission Color'].default_value = c
    b.inputs['Emission Strength'].default_value = 0 if metal else .22
    if mottle:
        t = n.new('ShaderNodeTexNoise')
        t.inputs['Scale'].default_value = scale
        r = n.new('ShaderNodeValToRGB')
        r.color_ramp.elements[0].position, r.color_ramp.elements[1].position = .3, .7
        r.color_ramp.elements[0].color = tuple(x * (1 - mottle) for x in c[:3]) + (1,)
        r.color_ramp.elements[1].color = tuple(min(1, x * (1 + mottle)) for x in c[:3]) + (1,)
        l.new(t.outputs['Fac'], r.inputs['Fac'])
        l.new(r.outputs['Color'], b.inputs['Base Color'])
    else:
        b.inputs['Base Color'].default_value = c
    return m


def mesh(name, verts, faces, mat, smooth=True):
    me = bpy.data.meshes.new(name)
    me.from_pydata([tuple(v) for v in verts], [], faces)
    if smooth:
        me.polygons.foreach_set('use_smooth', [True] * len(me.polygons))
    me.materials.append(mat)
    me.update()
    o = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(o)
    return o


def grid(fn, nu, nv, mat, name='grid'):
    """fn(u, v)：u 繞一圈（接起來），v 從 0 到 1。"""
    vs = [fn(i / nu, j / (nv - 1)) for j in range(nv) for i in range(nu)]
    fs = [(j * nu + i, j * nu + (i + 1) % nu, (j + 1) * nu + (i + 1) % nu, (j + 1) * nu + i)
          for j in range(nv - 1) for i in range(nu)]
    return mesh(name, vs, fs, mat)


def smooth_path(points, v):
    """經過各點的平滑曲線（Catmull-Rom）。"""
    p = [np.array(q, float) for q in points]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    s = v * (len(p) - 3)
    i = min(int(s), len(p) - 4)
    t = s - i
    a, b, c, d = p[i:i + 4]
    return .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)


def lathe(points, mat, bump=None, nu=96, nv=48, name='lathe'):
    """把側面輪廓 [(半徑, 高度)…] 轉一圈；bump(u, v) 是往外推的量。"""
    def fn(u, v):
        r, z = smooth_path(points, v)
        r = max(r, 0) + (bump(u, v) if bump else 0)
        return r * math.cos(u * TAU), r * math.sin(u * TAU), z
    return grid(fn, nu, nv, mat, name)


def ball(at, size, mat, turn=(0, 0, 0), name='ball'):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=32, location=at, rotation=turn)
    o = bpy.context.object
    o.scale = size if isinstance(size, tuple) else (size,) * 3
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    bpy.ops.object.shade_smooth()
    o.data.materials.append(mat)
    return o


def tube(points, radius, mat, closed=False):
    c = bpy.data.curves.new('tube', 'CURVE')
    c.dimensions = '3D'
    c.bevel_depth = radius
    c.bevel_resolution = 6
    s = c.splines.new('POLY')
    s.points.add(len(points) - 1)
    for p, q in zip(s.points, points):
        p.co = (*q, 1)
    s.use_cyclic_u = closed
    s.use_smooth = True
    c.materials.append(mat)
    c.use_fill_caps = True
    o = bpy.data.objects.new('tube', c)
    bpy.context.scene.collection.objects.link(o)
    return o


def ring(r, z, radius, mat, squash=1., n=96):
    return tube([(r * math.cos(i / n * TAU), r * math.sin(i / n * TAU) * squash, z) for i in range(n)], radius, mat, True)


def fuzz(o, count=9000, length=.045, thick=.0035):
    """表面短短的絨毛，跟角色的毛氈質感一致。"""
    m = o.modifiers.new('fuzz', 'PARTICLE_SYSTEM')
    s = m.particle_system.settings
    s.type = 'HAIR'
    s.count = int(count * 1.5)
    length *= .55
    s.hair_length = length
    s.hair_step = 3
    s.brownian_factor = length * .5
    s.child_type = 'INTERPOLATED'
    s.child_percent = 6
    s.rendered_child_count = 6
    s.roughness_2 = length * .5
    s.root_radius = 1
    s.tip_radius = .3
    s.radius_scale = thick
    return o


def soft_box(size, bevel, mat):
    bpy.ops.mesh.primitive_cube_add(size=1)
    o = bpy.context.object
    o.scale = size
    bpy.ops.object.transform_apply(scale=True)
    b = o.modifiers.new('b', 'BEVEL')
    b.width, b.segments = bevel, 6
    bpy.ops.object.modifier_apply(modifier='b')
    bpy.ops.object.shade_smooth()
    o.data.materials.append(mat)
    return o


# ---------- 帽子 ----------
def hat_flower():
    petal, core, leaf = material('EFC0C0'), material('E9B044'), material('8FA878')
    for k in range(5):
        a = k / 5 * TAU + math.pi / 2
        o = ball((.52 * math.cos(a), -.05, .35 + .52 * math.sin(a)), (.43, .15, .34), petal, (0, -a, 0))
        fuzz(o, 4000)
    fuzz(ball((0, -.17, .35), (.27, .17, .27), core), 3000, .05)
    for s, a in ((-1, .55), (1, .25)):
        o = ball((s * .86, .16, -.08), (.46, .08, .22), leaf, (0, s * a, 0))
        fuzz(o, 3000)


def hat_straw():
    straw = [material(c, .75, mottle=.25, scale=14) for c in ('E8C98C', 'DDB873')]
    band = material('C9705A')
    # 草繩一圈一圈盤起來：帽冠到帽簷。
    profile = [(0, .86), (.34, .85), (.62, .76), (.78, .55), (.84, .3), (.88, .08), (1.08, -.02), (1.32, -.05), (1.56, 0)]
    n = 21
    for i in range(n):
        r, z = smooth_path(profile, (i + .5) / n)
        rr = max(r, .03)
        k = max(12, int(rr * 46))
        pts = []
        for j in range(k * 6):
            a = j / (k * 6) * TAU
            w = .012 * math.sin(j / 6 * TAU + i * math.pi)
            wave = .035 * math.cos(2 * a + .6) * max(0, r - .9) / .6
            pts.append(((rr + w) * math.cos(a), (rr + w) * math.sin(a), z + abs(w) + wave))
        tube(pts, .062, straw[i % 2], True)
    fuzz(lathe([(.88, .06), (.93, .08), (.92, .3), (.86, .34)], band), 5000, .03)


def knit(cols, rows, depth):
    def f(u, v):
        x = abs(2 * ((u * cols) % 1) - 1)
        return depth * (.65 * math.sqrt(max(0, 1 - (2 * x - 1) ** 2)) + .35 * math.sin((v * rows + x * .55) * TAU))
    return f


def hat_beanie():
    wool, cuff, pom = material('7F9DB5'), material('E2D6C5'), material('E4D9C9')
    body = [(.96, .1), (1.0, .35), (.93, .68), (.7, .98), (.36, 1.15), (0, 1.2)]
    fuzz(lathe(body, wool, lambda u, v: knit(26, 13, .05)(u, v) * min(1, (1 - v) * 4), 520, 200), 5000, .035, .0025)
    brim = [(.93, -.1), (1.06, -.12), (1.13, .02), (1.13, .22), (1.05, .36), (.93, .34)]
    fuzz(lathe(brim, cuff, lambda u, v: .04 * abs(math.sin(u * 30 * math.pi)), 480, 40), 5000, .035, .0025)
    fuzz(ball((0, 0, 1.36), .27, pom), 9000, .16, .004)


def hat_chef():
    white, band = material('E0D4C3', mottle=.06), material('E4D9C9', mottle=.05)
    def puff(u, v):
        return .17 * (abs(math.sin(u * 8 * math.pi)) - .5) * math.sin(math.pi * min(1, v * 1.1)) ** .7
    fuzz(lathe([(.8, .42), (.95, .6), (1.24, 1.0), (1.26, 1.4), (.98, 1.72), (.5, 1.84), (0, 1.8)], white, puff, 280, 60), 9000, .035)
    fuzz(lathe([(.86, -.06), (.93, -.05), (.92, .2), (.9, .52), (.82, .58)], band), 6000, .03)


def hat_party():
    cone, dot, pom, trim = material('EFC870'), material('D97F68'), material('E3D7C6'), material('E3D7C6')
    def r(z):
        return .82 * (1 - z / 1.62)
    fuzz(lathe([(.82, 0), (r(.4), .4), (r(.8), .8), (r(1.2), 1.2), (.06, 1.5)], cone), 7000, .035)
    for a, z, s in ((-100, .38, .15), (-55, .66, .13), (-140, .72, .12), (-92, .98, .1), (-28, .3, .14), (-160, .28, .13), (-10, .85, .1)):
        t = math.radians(a)
        o = ball((r(z) * math.cos(t), r(z) * math.sin(t), z), (.04, s, s), dot, (0, -math.atan(.82 / 1.62), t))
        fuzz(o, 900, .03)
    for i in range(16):
        t = i / 16 * TAU
        fuzz(ball((.84 * math.cos(t), .84 * math.sin(t), .02), .15, trim), 900, .06)
    fuzz(ball((0, 0, 1.56), .22, pom), 7000, .11)


def hat_beret():
    felt, band = material('B4574C'), material('97453C')
    def fn(u, v):
        x, z = smooth_path([(.86, .1), (1.18, .16), (1.4, .36), (1.22, .6), (.7, .74), (0, .76)], v)
        a = u * TAU
        lean = min(1, z / .5)
        return x * math.cos(a) + .16 * lean, x * math.sin(a), z - .16 * lean * math.cos(a) * x
    fuzz(grid(fn, 96, 48, felt), 13000, .045)
    fuzz(lathe([(.84, -.06), (.92, -.05), (.94, .1), (.86, .2)], band), 5000, .035)
    tube([(.16, 0, .66), (.17, 0, .84), (.24, 0, .98)], .06, felt)


def hat_grad():
    felt, gold = material('4A4852'), material('E3AE48')
    fuzz(lathe([(.84, -.08), (.93, -.06), (.93, .2), (.86, .5)], felt), 7000, .035)
    b = soft_box((1.95, 1.95, .15), .07, felt)
    b.matrix_world = Matrix.Translation((0, 0, .56)) @ Matrix.Rotation(math.radians(38), 4, 'Z')
    fuzz(b, 10000, .035)
    fuzz(ball((0, 0, .67), (.12, .12, .07), gold), 800, .02)
    a = math.radians(-52)
    ex, ey = 1.22 * math.cos(a), 1.22 * math.sin(a)
    tube([(0, 0, .69), (ex * .5, ey * .5, .68), (ex * .92, ey * .92, .67), (ex, ey, .6), (ex, ey, .34)], .035, gold)
    ball((ex, ey, .3), .085, gold)
    for i in range(14):
        t = i / 14 * TAU
        tube([(ex + .05 * math.cos(t), ey + .05 * math.sin(t), .28), (ex + .1 * math.cos(t), ey + .1 * math.sin(t), -.06)], .025, gold)


def hat_halo():
    gold = material('F2C14E', .28, .55, 0)
    ring(.78, .62, .1, gold)


def hat_horns():
    band, horn, gem = material('5B4A78'), [material('F0DDB8'), material('D9A86A')], material('F2C14E', .3, .5, 0)
    fuzz(lathe([(.84, -.1), (.95, -.1), (1.0, .08), (.95, .26), (.84, .26)], band), 7000, .035)
    ball((0, -.97, .08), (.15, .09, .17), gem)
    # 兩支短短的角，先往外再往上彎，尖端是圓的，下面兩圈深色環。
    for s in (-1, 1):
        def fn(u, v, s=s):
            a = v * 1.35
            r = .27 * (1 - v) ** .5 * (1.12 - .3 * v)
            c = s * u * TAU
            x = .52 + .5 * math.sin(a) + r * math.cos(c) * math.cos(a * .5)
            z = .16 + 1.0 * v ** 1.15 - r * math.cos(c) * .5 * math.cos(a)
            return s * x, -.1 + r * math.sin(c), z
        o = grid(fn, 48, 60, horn[0])
        o.data.materials.append(horn[1])
        for p in o.data.polygons:
            p.material_index = int(.2 < p.index // 48 / 59 < .31 or .43 < p.index // 48 / 59 < .53)
        fuzz(o, 5000, .03)


# ---------- 道具 ----------
def prop_ball():
    colors = [material(c) for c in ('E2D6C4', 'D97F68', 'E2D6C4', '8FA878', 'E2D6C4', 'EFC870')]
    top = Matrix.Rotation(math.radians(24), 4, 'Y') @ Matrix.Rotation(math.radians(28), 4, 'X')
    for k, m in enumerate(colors):
        vs, n = [], 20
        for j in range(n + 1):
            for i in range(n + 1):
                a, p = (k + i / n) / 6 * TAU, j / n * math.pi
                groove = 1 - .035 * math.exp(-(min(i, n - i) / 1.3) ** 2) * math.sin(p)
                vs.append(Vector((math.sin(p) * math.cos(a), math.sin(p) * math.sin(a), math.cos(p))) * groove)
        w = n + 1
        o = mesh('gore', vs, [(j * w + i, (j + 1) * w + i, (j + 1) * w + i + 1, j * w + i + 1) for j in range(n) for i in range(n)], m)
        o.matrix_world = Matrix.Translation((0, 0, 1)) @ top
        fuzz(o, 3500, .04)
    cap = ball((0, 0, 0), (.17, .17, .05), material('EFC870'))
    cap.matrix_world = Matrix.Translation((0, 0, 1)) @ top @ Matrix.Translation((0, 0, .98))


def prop_plant():
    pot, soil, leaf = material('C97B5C'), material('6B4A38'), [material('8FA878'), material('7B9766')]
    fuzz(lathe([(0, 0), (.5, 0), (.56, .06), (.72, .8)], pot), 7000, .03)
    fuzz(lathe([(.68, .74), (.84, .76), (.86, .98), (.76, 1.03), (.68, .96)], pot), 6000, .03)
    fuzz(ball((0, 0, .92), (.7, .7, .08), soil), 3000, .04)
    # 毛氈葉子：由中間往外彎。
    for k, (a, h, lean, s) in enumerate(((-90, .95, .55, .4), (-165, 1.1, .8, .4), (-15, 1.1, .8, .4), (90, 1.55, .15, .42), (150, 1.4, .55, .36), (35, 1.35, .55, .36))):
        t = math.radians(a)
        d, side = Vector((math.cos(t), math.sin(t), 0)), Vector((-math.sin(t), math.cos(t), 0))
        def fn(u, v):
            c = u * TAU
            w = s * math.sin(math.pi * min(1, .06 + v * .94)) ** .55
            mid = d * (lean * v ** 1.7) + Vector((0, 0, .9 + h * (v - .22 * lean * v * v)))
            n = Vector((d.x * .8, d.y * .8, -.5))
            return mid + side * (w * math.cos(c)) + n * (.075 * math.sin(c) - .1 * abs(math.cos(c)) * w)
        fuzz(grid(fn, 32, 24, leaf[k % 2]), 3500, .04)


def prop_balloon():
    skin, line = material('DB8672', .5, 0, .04), material('B9A48C', mottle=0)
    lathe([(0, 1.62), (.1, 1.64), (.42, 1.86), (.72, 2.3), (.78, 2.72), (.55, 3.13), (.2, 3.3), (0, 3.32)], skin)
    lathe([(0, 1.66), (.06, 1.62), (.13, 1.52), (.09, 1.51), (0, 1.54)], skin)
    tube([(.09 * math.sin(i / 40 * TAU * 1.1) * (i / 40), 0, 1.55 - i / 40 * 1.62) for i in range(41)], .018, line)


def prop_basket():
    weave = [material(c, .8, mottle=.2, scale=12) for c in ('D9AE74', 'C6965A')]
    cloth, check = material('E4D8C6'), material('D97F68')
    n = 26
    for j in range(8):
        z = .09 + j * .115
        r = .86 + .02 * j
        pts = []
        for i in range(n * 8):
            a = i / (n * 8) * TAU
            q = r + .035 * math.sin(i / 8 * math.pi + j * math.pi)
            pts.append((q * math.cos(a) * 1.18, q * math.sin(a) * .85, z))
        tube(pts, .066, weave[j % 2], True)
    for z, r, w in ((.05, .87, .08), (1.0, 1.04, .1)):
        for k in (0, 1):
            tube([((r + .03 * math.cos(i / 4 + k * math.pi)) * math.cos(i / 200 * TAU) * 1.18,
                   (r + .03 * math.cos(i / 4 + k * math.pi)) * math.sin(i / 200 * TAU) * .85,
                   z + .04 * math.sin(i / 4 + k * math.pi)) for i in range(200)], w * .75, weave[k], True)
    for k in (0, 1):
        tube([(1.1 * math.cos(i / 60 * math.pi), .05 * math.sin(i / 2.2 + k * math.pi),
               1.0 + (1.08 + .03 * math.cos(i / 2.2 + k * math.pi)) * math.sin(i / 60 * math.pi)) for i in range(61)], .062, weave[k])
    # 格子布與露出來的蘋果、麵包。
    fuzz(ball((-.45, -.1, 1.12), .36, material('C8553F')), 3500, .03)
    fuzz(ball((.36, .08, 1.14), (.5, .3, .3), material('DDA35F'), (0, -.35, 0)), 4500, .03)
    def fn(u, v):
        a = u * TAU
        r = 1.0 + .13 * math.sin(v * math.pi)
        drop = v * (.42 + .1 * math.cos(a * 9))
        return r * math.cos(a) * 1.2, r * math.sin(a) * .88, 1.13 - drop + .04 * math.sin(v * math.pi)
    o = grid(fn, 288, 24, cloth)
    o.data.materials.append(check)
    for p in o.data.polygons:
        i, j = p.index % 288, p.index // 288
        p.material_index = int((i // 8 + j // 6) % 2)
    fuzz(o, 7000, .025)


HATS = [hat_flower, hat_straw, hat_beanie, hat_chef, hat_party, hat_beret, hat_grad, hat_halo, hat_horns]
PROPS = [prop_ball, prop_plant, prop_balloon, prop_basket]


def stage(size):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    s.render.engine = 'CYCLES'
    s.cycles.samples = 64
    s.cycles.use_denoising = False
    s.cycles.max_bounces = 5
    s.render.film_transparent = True
    s.render.resolution_x = s.render.resolution_y = size * 2
    s.view_settings.view_transform = 'Standard'
    w = bpy.data.worlds.new('w')
    s.world = w
    w.use_nodes = True
    w.node_tree.nodes['Background'].inputs[0].default_value = (1, .96, .91, 1)
    w.node_tree.nodes['Background'].inputs[1].default_value = .62
    for at, power, wide in (((-3, -5, 6), 330, 4), ((4, -5, 2.5), 90, 5)):
        l = bpy.data.lights.new('l', 'AREA')
        l.energy, l.size, l.color = power, wide, (1, .95, .88)
        o = bpy.data.objects.new('l', l)
        o.location = at
        o.rotation_euler = (Vector((0, 0, .6)) - Vector(at)).to_track_quat('-Z', 'Y').to_euler()
        s.collection.objects.link(o)
    return s


def shoot(s, base, path, size):
    c = bpy.data.cameras.new('c')
    c.type, c.ortho_scale = 'ORTHO', VIEW
    o = bpy.data.objects.new('c', c)
    s.collection.objects.link(o)
    back = Vector((0, -math.cos(PITCH), math.sin(PITCH)))
    up = Vector((0, math.sin(PITCH), math.cos(PITCH)))
    o.location = back * 12 + up * (VIEW * (base - .5))
    o.rotation_euler = (math.pi / 2 - PITCH, 0, 0)
    s.camera = o
    with tempfile.TemporaryDirectory() as d:
        s.render.filepath = os.path.join(d, 'x.png')
        bpy.ops.render.render(write_still=True)
        im = Image.open(s.render.filepath).convert('RGBA')
    im.resize((size, size), Image.LANCZOS).save(path, 'WEBP', quality=90, method=6)


def main(names):
    os.makedirs(OUT, exist_ok=True)
    for make in HATS + PROPS:
        name = make.__name__
        if names and name not in names:
            continue
        kind = name.split('_')[0]
        for turn, tail in ((0, ''), (SIDE, '_side')) if kind == 'hat' else ((0, ''),):
            s = stage(SIZE[kind])
            make()
            if turn:
                pivot = bpy.data.objects.new('pivot', None)
                s.collection.objects.link(pivot)
                for o in list(s.objects):
                    if o.type in ('MESH', 'CURVE'):
                        o.parent = pivot
                pivot.rotation_euler = (0, 0, turn)
            shoot(s, HAT_BASE if kind == 'hat' else PROP_BASE, f'{OUT}/outfit_{name}{tail}.webp', SIZE[kind])


if __name__ == '__main__':
    main(sys.argv[1:])

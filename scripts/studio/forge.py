"""Run from repository root via Blender. Units in the plans below match ToyView."""
import bpy, os, sys, math
from math import sin,cos,pi,radians,atan2,hypot
from mathutils import Vector
from pathlib import Path

root=Path.cwd()
out=root/'.audit'/'studio'
out.mkdir(parents=True,exist_ok=True)
args=sys.argv[sys.argv.index('--')+1:] if '--' in sys.argv else []
density=int(os.getenv('DENSITY',4))
samples=int(os.getenv('SAMPLES',28))
scale=.01
bpy.ops.wm.read_factory_settings(use_empty=True)
scene=bpy.context.scene
scene.render.engine='CYCLES'
scene.cycles.samples=samples
scene.cycles.use_denoising=True
scene.cycles.max_bounces=5
scene.cycles.diffuse_bounces=2
scene.cycles.glossy_bounces=4
scene.cycles.sample_clamp_indirect=6
scene.render.film_transparent=True
scene.render.image_settings.file_format='PNG'
scene.render.image_settings.color_mode='RGBA'
scene.render.resolution_percentage=100
scene.render.use_persistent_data=False
scene.view_settings.view_transform='AgX'
scene.view_settings.look='AgX - Medium High Contrast'
scene.view_settings.exposure=.32
prefs=bpy.context.preferences.addons['cycles'].preferences
if sys.platform=='darwin' and not os.getenv('CPU'):
    prefs.compute_device_type='METAL'
    prefs.refresh_devices()
    for d in prefs.devices: d.use=d.type=='METAL'
    if any(d.use for d in prefs.devices): scene.cycles.device='GPU'
scene.world=bpy.data.worlds.new('Studio graphite')
scene.world.color=(.09,.10,.14)
bpy.context.preferences.filepaths.save_version=0
rig=bpy.data.collections.new('Studio')
scene.collection.children.link(rig)
def link(name,data,xyz,collection):
    ob=bpy.data.objects.new(name,data)
    collection.objects.link(ob)
    ob.location=xyz
    return ob
cam=link('Product camera',bpy.data.cameras.new('Orthographic'),(0,-.94,10),rig)
cam.data.type='ORTHO'
cam.rotation_euler=(math.atan(.094),0,0)
scene.camera=cam
def softbox(name,pos,w,h,power,tint):
    light=bpy.data.lights.new(name,'AREA')
    light.shape='RECTANGLE'
    light.size=w
    light.size_y=h
    light.energy=power
    light.color=tint
    o=link(name,light,pos,rig)
    o.rotation_euler=(-Vector(pos)).to_track_quat('-Z','Y').to_euler()
softbox('Porcelain key',(-3,2.4,4.4),4,2.5,360,(1,.97,.92))
softbox('Tall strip',(3.4,.8,2.5),.68,5,180,(.72,.84,1))
softbox('Crown',(.9,4,.8),4,.55,190,(1,.88,.72))
softbox('Left rim',(-3,-1,.4),.4,2,70,(.76,.85,1))
softbox('Front card',(0,-3,1.5),5,.55,52,(1,.83,.69))
softbox('Top ribbon',(.6,.55,5),1.35,5,13,(1,1,1))
def mat(name,rgb,metal,rough,grain=0,coat=0):
    m=bpy.data.materials.new(name)
    if not m.node_tree: m.use_nodes=True
    n=m.node_tree.nodes
    connect=m.node_tree.links.new
    bs=n.get('Principled BSDF')
    v=tuple((int(rgb[i:i+2],16)/255)**2.2 for i in (0,2,4))+(1,)
    m.diffuse_color=v
    for k,x in [('Base Color',v),('Metallic',metal),('Roughness',rough),('Coat Weight',coat),('Coat Roughness',.21)]:
        bs.inputs[k].default_value=x
    if grain:
        tc=n.new('ShaderNodeTexCoord')
        noise=n.new('ShaderNodeTexNoise')
        noise.inputs['Scale'].default_value=285
        noise.inputs['Detail'].default_value=1.2
        connect(tc.outputs['Object'],noise.inputs['Vector'])
        bump=n.new('ShaderNodeBump')
        bump.inputs['Strength'].default_value=grain
        bump.inputs['Distance'].default_value=.0015
        connect(noise.outputs['Fac'],bump.inputs['Height'])
        connect(bump.outputs[0],bs.inputs['Normal'])
    return m
def spun(m):
    n=m.node_tree.nodes
    bs=n.get('Principled BSDF')
    tan=n.new('ShaderNodeTangent')
    tan.direction_type='RADIAL'
    tan.axis='Z'
    m.node_tree.links.new(tan.outputs[0],bs.inputs['Tangent'])
    bs.inputs['Anisotropic'].default_value=.94
    return m
turned=spun(mat('Sunburst titanium','AEB1B5',1,.385,.1))
smoke=spun(mat('Sunburst tungsten','61656A',.96,.37,.14))
steel=mat('Satin titanium','C4C6CB',.94,.29,.20)
bright=mat('Diamond cut edge','E2E1DE',1,.16,.04)
black=mat('DLC black','191B20',.65,.32,.22)
gun=mat('Bead blasted graphite','484B52',.88,.33,.25)
coal=mat('Black POM','16171A',.14,.49,.18)
deep=mat('Recess','07070A',.1,.61)
orange=mat('Vermilion enamel','FF4409',.1,.29,.05,.28)
amber=mat('Copper anodized','DE6127',.79,.27,.13)
brass=mat('Champagne brass','E8B576',.91,.24,.14)
ivory=mat('Ceramic ivory','DFDBCD',.08,.29,.15,.24)
ink=mat('Laser marking','C3C5BF',.33,.36)
glass=mat('Smoked sapphire','080A0B',.27,.24,0,.16)
rubber=mat('Silicone','292A2C',.02,.57,.23)
green=mat('Petrol enamel','38766E',.43,.32,.10,.25)
parts={}
def part(name,w,h=None):
    global current
    current=bpy.data.collections.new(name)
    scene.collection.children.link(current)
    parts[name]=(current,w,h or w)
def obj(name,data,x,y,z,m,rot=0):
    o=link(name,data,(x*scale,y*scale,z*scale),current)
    o.rotation_euler[2]=radians(rot)
    data.materials.append(m)
    return o
def mesh(name,verts,faces,x,y,z,m,b=0,rot=0):
    me=bpy.data.meshes.new(name)
    me.from_pydata([(u*scale,v*scale,w*scale) for u,v,w in verts],[],faces)
    me.update()
    o=obj(name,me,x,y,z,m,rot)
    if b:
        mod=o.modifiers.new('Edge break','BEVEL')
        mod.width=b*scale
        mod.segments=4
        mod.limit_method='ANGLE'
        mod.angle_limit=.35
        mod.harden_normals=True
        mod.use_clamp_overlap=False
        norm=o.modifiers.new('Broad face normals','WEIGHTED_NORMAL')
        norm.keep_sharp=True
    return o
def extrude(name,pts,x,y,z,h,m,b=0,rot=0):
    n=len(pts)
    verts=[(u,v,t) for t in (0,h) for u,v in pts]
    faces=[tuple(reversed(range(n))),tuple(range(n,2*n))]
    faces.extend((i,(i+1)%n,(i+1)%n+n,i+n) for i in range(n))
    return mesh(name,verts,faces,x,y,z,m,b,rot)
def box(x,y,z,w,d,h,r,m,b=.3,rot=0):
    r=min(r,w*.499,d*.499)
    pts=[]
    steps=12 if r>5 else 5
    for i,(u,v) in enumerate(((1,1),(-1,1),(-1,-1),(1,-1))):
        for j in range(steps+1):
            a=pi/2*(i+j/steps)
            pts.append((u*(w/2-r)+r*cos(a),v*(d/2-r)+r*sin(a)))
    return extrude('Milled block',pts,x,y,z,h,m,b,rot)
def circle(n,r,shift=0):
    return [(r*cos(i*2*pi/n+shift),r*sin(i*2*pi/n+shift)) for i in range(n)]
def disc(r,z,h,m,b=.4,x=0,y=0,n=None):
    return extrude('Turned blank',circle(n or (160 if r>30 else 72 if r>6 else 40),r),x,y,z,h,m,b)
def lathe(profile,m,x=0,y=0,n=144,smooth=False):
    # Closed radial cross-section, counterclockwise in the radius / height plane.
    verts=[(u*r,v*r,z) for r,z in profile for u,v in circle(n,1)]
    faces=[]
    for j in range(len(profile)):
        k=(j+1)%len(profile)
        for i in range(n):
            l=(i+1)%n
            faces.append((j*n+i,j*n+l,k*n+l,k*n+i))
    o=mesh('Turned profile',verts,faces,x,y,0,m)
    if smooth:
        for p in o.data.polygons:p.use_smooth=True
    return o
def ring(r,w,z,h,m,b=.28,x=0,y=0):
    b=min(w*.4,h*.45,b)
    return lathe([(r-w,z),(r,z),(r,z+h-b),(r-b,z+h),(r-w+b,z+h),(r-w,z+h-b)],m,x,y,192 if r>55 else 80 if r>8 else 48)
def bead(r,w,z,m,x=0,y=0):
    return lathe([(r+u,z+v) for u,v in circle(14,w)],m,x,y,160 if r>40 else 80,True)
def polar(r,a):
    return r*cos(radians(a)),r*sin(radians(a))
def stripe(r,a,z,width,length,h,m,b=.1):
    x,y=polar(r,a)
    return box(x,y,z,length,width,h,width*.32,m,b,a)
def screw(x,y,z,r=5):
    disc(r+1,z,.4,deep,.1,x,y)
    ring(r,.85,z+.3,.75,bright,.2,x,y)
    disc(r-.65,z+.5,1.1,gun,.5,x,y)
    pts=[polar(r*(.56 if i%2==0 else .34),i*30+12) for i in range(12)]
    extrude('Torx',pts,x,y,z+1.58,.11,deep)
def text(s,x,y,z,size,m=ink,rot=0):
    d=bpy.data.curves.new('Engraving','FONT')
    d.body=s
    d.align_x=d.align_y='CENTER'
    d.size=size*scale
    d.space_character=1.2
    d.extrude=.0003
    return obj(s,d,x,y,z,m,rot)
def logo(x,y,z,size,m):
    for i,h in enumerate([.55,1,.72]):
        box(x+(i-1)*size*.31,y,z,size*.16,h*size,.4,.5,m,.08,-18)
def hub(r,z,x=0,y=0,m=steel):
    disc(r,z,5,black,1,x,y)
    ring(r-1,2,z+4,2,bright,.6,x,y)
    disc(r-3,z+4,3,m,1,x,y)
    ring(r-6,.75,z+7,.15,gun,.06,x,y)
    screw(x,y,z+7,r*.27)
def roundbase(r):
    disc(r-2,-19,15,black,4)
    ring(r,5,-13,9,gun,1.7)
    disc(r-1,-7,7,gun,2.3)
    ring(r-2,1.3,-1,1.3,bright,.4)
    disc(r-7,-1,2,black,.8)
    ring(r-9,1,1,.4,deep,.1)
def plate(w,h,r):
    box(0,0,-19,w-2,h-2,14,r,black,3)
    box(0,0,-10,w,h,8,r,steel,2)
    box(0,0,-7,w-2,h-2,8,r-1,gun,2.7)
    box(0,0,0,w-10,h-10,2,r-4,black,.85)
    for x in (-1,1):
        for y in (-1,1):screw((w/2-16)*x,(h/2-16)*y,2)
def dial():
    part('dial_base',308)
    roundbase(146)
    ring(138,4,1,2,black)
    ring(136,1.8,3,.6,amber)
    ring(132,22,1,2,coal,.8)
    ring(113,5,3,3,deep)
    for a in range(30,360,60):screw(*polar(140,a),.3,3.35)
    part('dial_grip',232)
    disc(110,0,12,black,3)
    ring(109,10,6,11,gun,1.7)
    for i in range(120):
        stripe(104.8,3*i,15,3.55,9.1,3,gun,.76)
    ring(100,3,12,6,bright,.9)
    disc(98,12,7,turned,2)
    ring(95,1,19,.2,gun,.08)
    ring(93,.65,19,.2,bright,.08)
    for i in range(46): ring(91-i*.84,.20,19,.055,turned,.025)
    ring(52,3.5,19,1,black,.4)
    ring(49,1.5,19,1.4,bright,.4)
    disc(47.5,19,.65,glass,.3)
    for i in range(4):ring(55+i*.78,.38,19,.15,gun,.065)
    part('dial_index',32,64)
    box(0,0,0,12,40,2,5,black,.85)
    box(0,0,1,8.7,37,3,4,orange,1.4)

def render():
    for name,(coll,w,h) in parts.items():
        if args and name not in args:continue
        for c,_,_ in parts.values():c.hide_render=c!=coll
        scene.render.resolution_x=w*density
        scene.render.resolution_y=h*density
        cam.data.ortho_scale=max(w,h)*scale
        scene.render.filepath=str(out/(name+'.png'))
        print('RENDER',name,flush=True)
        bpy.ops.render.render(write_still=True)
    if not args or 'save' in args:
        # Keep each component with its own camera and framing in an editable scene.
        for name,(coll,w,h) in parts.items():
            coll.hide_render=False
            stage=scene.copy()
            stage.name=name
            stage.use_fake_user=True
            for c in list(stage.collection.children):
                if c not in (coll,rig):stage.collection.children.unlink(c)
            camera=cam.copy()
            camera.data=cam.data.copy()
            stage.collection.objects.link(camera)
            stage.camera=camera
            camera.data.ortho_scale=max(w,h)*scale
            stage.render.resolution_x=w*density
            stage.render.resolution_y=h*density
            stage.render.filepath='//'+name+'.png'
        for coll,_,_ in parts.values(): scene.collection.children.unlink(coll)
        # Assembly scenes use linked collection instances so edits propagate from each pass.
        assemblies={
            '01 Dial': [('dial_base',),('dial_grip',0,0,6),('dial_index',0,75,25.3)],
            '02 Slider': [('slide_body',),('slide_tab',0,0,25)],
            '03 Key': [('key_body',),('key_cap',0,0,19)],
            '04 Spinner': [('spinner',),('spinner_hub',0,0,15)],
            '05 Ratchet': [('ratchet_body',),('ratchet_wheel',0,0,7),('ratchet_hub',0,0,22),('pawl',-30,114,16)],
            '06 Gears': [('gear_body',),('gear_88_16',-51,51,10,-45),('gear_66_12',58,-58,10,-240)],
            '07 Return': [('return_body',),('return_plate',0,0,4),('return_stop',110,26,14)],
            '08 Pendulum': [('pendulum_body',),('pendulum_rod',0,2,10),('pendulum_bob',0,-81,18),('pendulum_pivot',0,85,18)],
            '09 Recoil': [('dial_base',),('recoil_grip',0,0,6),('dial_index',0,75,26)],
            '10 Joystick': [('stick_body',),('stick_boot',0,0,11),('stick_cap',0,0,30)],
            '11 Spring': [('bolt_body',),('bolt_pin',-23,91,35)],
            '12 Bubbles': [('pop_body',)]+[('pop_'+m+'_out',x*85,(1-i)*85,8,0,.85) for i,m in enumerate(('ivory','slate','orange')) for x in (-1,0,1)],
            '13 Rollers': [('rolls_body',)]+[('roll_00',x,0,12) for x in (-88,0,88)],
            '14 Flywheel': [('dial_base',),('fly_grip',0,0,6)],
            '15 Press': [('press_body',),('press_handle',0,48,54)]+[('coil_240',x,-88,34) for x in (-84,84)],
            '16 Shuttle': [('shuttle_body',),('shuttle_car',0,0,54)]+[('coil_176',0,y,34) for y in (-120,120)],
            '17 Torsion': [('torsion_body',),('torsion_arm',0,-18,21),('torsion_hub',0,124,35)],
            '18 Selector': [('selector_rail',),('selector_cap_4',-2,0,14)]
        }
        cam.data.ortho_scale=4.3
        scene.render.resolution_x=scene.render.resolution_y=1600
        stages=[scene]+[scene.copy() for _ in range(len(assemblies)-1)]
        for stage,(name,pieces) in zip(stages,assemblies.items()):
            stage.use_fake_user=True
            stage.name=name
            stage.render.filepath='//'+name+'.png'
            if pieces[0][0] in ('press_body','shuttle_body','torsion_body'):
                camera=cam.copy()
                camera.data=cam.data.copy()
                stage.collection.objects.link(camera)
                stage.camera=camera
                camera.data.ortho_scale=5.4
                stage.render.resolution_x=1040
            def instance(part_name,x=0,y=0,z=0,angle=0,size=1):
                ob=link(part_name,None,Vector((x,y,z))*scale,stage.collection)
                ob.instance_type='COLLECTION'
                ob.instance_collection=parts[part_name][0]
                ob.empty_display_size=.08
                ob.rotation_euler.z=radians(angle)
                ob.scale=(size,size,size)
            for piece in pieces: instance(*piece)
        for screen in bpy.data.screens:
            for area in screen.areas:
                if area.type=='VIEW_3D':
                    area.spaces.active.overlay.show_overlays=False
                    area.spaces.active.region_3d.view_perspective='CAMERA'
                    area.spaces.active.shading.color_type='MATERIAL'
        (root/'dist').mkdir(exist_ok=True)
        bpy.ops.wm.save_as_mainfile(filepath=str(root/'dist'/'CyberEDC-Studio.blend'),compress=True)

def slide():
    part('slide_body',216,400)
    plate(192,370,39)
    box(0,0,2,142,332,2,30,gun,.8)
    box(0,0,4,135,321,2,29,deep,.9)
    box(0,0,6,126,311,2,26,coal,.9)
    for s in [-1,1]:
        x=47*s
        box(x,0,8,15,277,2,7,deep,.8)
        box(x,0,10,10,267,6,5,steel,2.7)
        for y in [-135,135]:
            box(x,y,10,19,16,7,5,gun,2)
        for i in range(27):
            box(83*s,(i-13)*10,2,10 if i%5==3 else 5,1.1,.2,.4,ink if i%5==3 else gun,.07)
    for y in (-130,130): box(0,y,8,37,8,3,3,black,1.2)
    for x in (-20,20):
        box(x,0,8,3,229,1,1,black,.35)
    text('F L U X',0,172,2.2,9)
    logo(0,-172,2.2,9,orange)
    part('slide_tab',184,118)
    box(0,0,-8,167,100,12,21,black,3)
    box(0,0,0,168,98,8,21,amber,2)
    box(0,0,5,168,94,11,20,steel,4)
    box(0,0,14,157,84,6,15,gun,2.5)
    box(0,0,20,123,71,1,11,black,.4)
    for i in range(-3,4):
        box(0,i*9,21,103-2*abs(i)**2,5,3.4,2.3,gun,1.5)
    for s in (-1,1):
        box(70*s,0,20,13,6,1,2,orange,.3)
        for y in (-27,27): screw(70*s,y,20,3.6)

def key():
    part('key_body',320)
    plate(280,280,48)
    box(0,0,2,256,256,5,43,gun,2)
    ring(122,9,7,4,steel,1.5)
    ring(116,7,10,3,black,.9)
    disc(110,7,3,deep,.75)
    for a in range(0,360,5):
        stripe(105,a,10,2.4,8,1.8,amber if a%45==0 else gun,.45)
    ring(98,1.5,10,1,bright)
    for a in range(45,360,90): screw(*polar(147,a),7,5)
    text('P U S H',0,-131,2.1,8)
    part('key_cap',204)
    disc(94,-8,14,black,4)
    ring(93,4,1,7,amber,1.5)
    disc(91,3,20,orange,9)
    ring(79,1.25,23,.35,amber,.12)
    for a in range(0,360,10): stripe(72,a,23,1,3,.25,amber,.1)
    logo(0,0,23,42,ivory)

def spinner():
    part('spinner',320)
    pts=[]
    for i in range(360):
        a=radians(i)
        r=98-47*sin(3*a)
        pts.append((r*cos(a),r*sin(a)))
    extrude('Tri-lobe body',pts,0,0,-13,23,steel,4)
    extrude('Inlaid core',[(x*.957,y*.957) for x,y in pts],0,0,9,6,gun,2.5)
    for i in range(3):
        a=90+i*120
        x,y=polar(97,a)
        disc(40,15,3,black,1,x,y)
        ring(38,7,18,4,amber if i==0 else brass,1.5,x,y)
        ring(32,3,18,3,bright,.75,x,y)
        disc(29,18,2,deep,.9,x,y)
        disc(24,20,6,smoke,2,x,y)
        ring(20,.8,26,.3,bright,.12,x,y)
        screw(x,y,26,8)
        for s in (-1,1):screw(*polar(61,a+s*27),15,3)
    part('spinner_hub',112)
    disc(49,0,6,black,1.5)
    ring(46,3,6,2,bright,.6)
    disc(43,6,7,turned,3)
    for i in range(3):ring(37-i*2,.7,13,.35,gun,.14)
    logo(0,0,13,23,black)

def gears():
    part('gear_body',318)
    plate(294,294,38)
    for x,y,r in [(-51,51,94),(58,-58,74)]:
        disc(r,2,1.5,deep,.5,x,y)
        ring(r-3,6,3.5,1,gun,.3,x,y)
        for i in range(4):ring(r-15-i*10,1.2,3.5,.8,black,.3,x,y)
    text('3 / 4',88,109,2.3,12)
    for y in range(3):box(-91,-76-y*10,2,53,3,2,1,gun,.8)
    logo(-92,-115,2.2,12,orange)
    for n in (9,12,15,16,18,20,24):
        for r in ([88,66] if n==12 else [88] if n in (16,20,24) else [66]):
            part('gear_%d_%d'%(r,n),r*2+32)
            m=brass if r==88 else steel
            module=2*r/n
            pts=[]
            for i in range(n):
                for f,offset in [(-.5,-.67),(-.34,-.67),(-.16,.53),(.16,.53),(.34,-.67)]:
                    pts.append(polar(r+module*offset,(i+f)*360/n))
            extrude('Gear blank',pts,0,0,-5,12,m,1.3)
            ring(r*.81,1.7,7,.5,gun,.19)
            ring(r*.77,1.2,7,.5,bright,.15)
            disc(r*.735,7,.6,black,.29)
            for i in range(6):
                a=i*60
                stripe(r*.50,a,7,11,r*.49,4,m,1.6)
                x,y=polar(r*.64,a)
                disc(2.7,11,.5,orange if not i else gun,.2,x,y)
            hub(r*.34,9,m=m)

def ratchet():
    part('ratchet_body',312)
    roundbase(146)
    ring(136,12,1,4,steel,1.3)
    ring(131,2,5,.5,black)
    for a in range(0,360,45):screw(*polar(131,a),5,4)
    disc(123,1,1,deep)
    part('ratchet_wheel',250)
    pts=[]
    for i in range(24):
        for f,r in [(0,99),(.04,119),(.24,119),(.94,99)]:
            pts.append(polar(r,(i+f)*15))
    extrude('Pawl teeth',pts,0,0,-4,12,steel,1.3)
    disc(95,8,4,smoke,1.6)
    ring(91,2,12,.5,bright,.2)
    for a in range(0,360,15):
        stripe(80,a,12,4,13,1.3,orange if a==90 else black,.38)
    ring(68,5,12,2,amber,.9)
    disc(61,12,3,black,1.4)
    part('pawl',112,54)
    box(0,0,0,84,16,8,6,orange,2.6,-15)
    screw(-32,9,8,8)
    part('ratchet_hub',128)
    hub(54,0,m=turned)
    for a in range(0,360,120):screw(*polar(35,a),7,4)

def rotary():
    part('return_body',314)
    roundbase(147)
    ring(140,9,1,3,amber,1)
    for a in range(0,360,6):stripe(136,a,4,1.6,6,.45,gun,.17)
    part('return_plate',274)
    disc(130,-2,8,turned,2)
    ring(127,2,6,.4,bright)
    ring(124,.9,6,.4,gun)
    for i in range(10):
        a=62+i*30
        x,y=polar(96,a)
        ring(22,3,6,3,bright,.8,x,y)
        disc(19,6,1.2,coal,.5,x,y)
        text(str((i+1)%10),x,y,7.3,17,ivory,a-90)
    disc(66,6,4,black,2)
    ring(63,3,10,1.3,brass)
    disc(58,10,2,glass,.9)
    part('return_stop',84,48)
    box(0,0,0,69,20,8,8,orange,3,12)
    screw(23,5,8,7)


def pendulum():
    part('pendulum_body',320,324)
    plate(300,300,46)
    box(0,0,2,272,268,5,37,gun,2.3)
    box(0,0,7,262,258,1,34,coal,.45)
    for i in range(-13,14):
        a=i*5
        x,y=polar(119,a-90)
        box(x,y+85,8,2.4 if i%3==0 else 1.2,13 if i%3==0 else 7,1,.5,orange if i==0 else ink,.15,a)
    text('P E N D U L U M',0,-114,8.2,8)
    for i in (-1,1):
        for j in (-1,1): screw(i*116,j*112,8,4)
    part('pendulum_rod',24,172)
    box(0,0,0,13,166,7,5,steel,3.2)
    box(0,0,7,2,155,.5,.8,gun,.18)
    part('pendulum_pivot',76)
    hub(31,0,m=turned)
    part('pendulum_bob',88)
    disc(39,0,6,black,2)
    ring(38,4,5,4,amber,1.5)
    lathe([(1,5),(35,5)]+[(35*cos(i*pi/48),7+22*sin(i*pi/48)) for i in range(24)],brass,smooth=True)
    disc(11,28,2,black,.9)
    disc(7,30,2,orange,.9)

def selectors():
    # The thumb travels in a 256-unit pocket. Type is engraved dynamically in the app.
    part('selector_rail',356,78)
    box(0,0,-8,344,66,8,20,steel,2.8)
    box(0,0,-3,342,64,6,19,gun,2.5)
    box(0,0,2,335,57,2,16,black,.95)
    box(30,0,4,266,52,2,14,gun,.9)
    box(30,0,6,263,49,1,13,deep,.45)
    box(30,0,7,259,45,1,12,coal,.45)
    for y in (-19,19): screw(-154,y,4,3.4)
    for i in range(4):box(-125+(i-1.5)*6,-15,4,3,2,.6,.7,orange if i==0 else steel,.23)
    for n in (2,4):
        part('selector_cap_'+str(n),256//n+8,56)
        w=256/n-3
        box(0,0,-5,w,43,7,12,black,2.5)
        box(0,0,1,w-1,42,5,11,steel,2)
        box(0,0,5,w-4,39,4,10,amber,1.9)
        box(0,0,7,w-5,38,5,9,orange,2.3)
        for i in range(3):box((i-1)*4,-13,12,2,1.5,.35,.65,amber,.14)

def custom_dials():
    for fly in (True,False):
        part('fly_grip' if fly else 'recoil_grip',236)
        disc(110,0,14,black,3)
        ring(109,11,9,7,brass if fly else steel,2)
        for i in range(80):
            stripe(104,i*4.5,15,4.5,10,3,brass if fly else gun,.75)
        ring(99,3,13,4,bright,1)
        disc(96,12,7,smoke if fly else green,2)
        if fly:
            for a in range(0,360,45):
                x,y=polar(74,a)
                ring(17,3,19,2,brass,.85,x,y)
                disc(14,19,1,deep,.45,x,y)
                ring(12,1,20,.75,gun,.3,x,y)
                disc(9,19,3,orange if a==90 else smoke,1,x,y)
                if a==90:
                    ring(12,2.3,21,1,orange,.4,x,y)
                    stripe(93,90,19,3.8,6,2,orange,.8)
                screw(*polar(87,a+22.5),19,3.5)
            ring(55,2,19,1,brass)
        else:
            for r in [90,88,86,58,60,62]: ring(r,.9,19,.7,bright)
            for a in (0,180):
                for j in (-1,0,1):
                    stripe(74,a+j*6,19,2,14,1,ivory,.4)
            for a in (45,135,225,315):screw(*polar(74,a),19,5)
        ring(53,4,19,2,black,.8)
        ring(50,2,20,1.25,bright,.55)
        disc(48,19,1,glass,.35)

def wire(name,points,diameter,material):
    data=bpy.data.curves.new(name,'CURVE')
    data.dimensions='3D'
    data.bevel_depth=diameter*scale/2
    data.bevel_resolution=4
    data.use_fill_caps=True
    path=data.splines.new('POLY')
    path.points.add(len(points)-1)
    for v,(x,y,z) in zip(path.points,points):v.co=(x*scale,y*scale,z*scale,1)
    obj(name,data,0,0,0,material)

def compression():
    for length in range(48,353,16):
        part('coil_'+str(length),54,length+18)
        # Ten turns, fixed wire gauge. Only the pitch changes under load.
        points=[]
        for i in range(641):
            a=i*pi/32
            points.append((18*cos(a),length*(i/640-.5),18*sin(a)))
        wire('Cold wound stainless',points,5.5,steel)
    part('press_body',312,514)
    plate(288,490,40)
    box(0,0,2,258,444,6,26,gun,2.4)
    box(0,0,8,248,434,2,22,deep,.8)
    for x in (-84,84):
        box(x,0,10,64,426,2,18,coal,.9)
        box(x,0,12,13,420,11,6,steel,5)
        for y in (-208,208):
            box(x,y,21,60,15,8,5,amber,2)
            box(x,y,29,56,7,4,3,steel,1.8)
    for i in range(-19,20):
        box(0,i*10,10,30 if i%5==0 else 14,1.8,1,.7,orange if i%5==0 else gun,.3)
    logo(0,-232,2.2,12,orange)
    part('press_handle',264,68)
    box(0,0,-4,248,50,12,12,black,4)
    box(0,0,4,246,46,11,11,steel,4)
    box(0,0,14,197,39,6,10,amber,2)
    box(0,0,18,194,36,5,9,orange,2.4)
    for i in range(-9,10):box(i*9,0,23,4,22,2,2,orange,.9)
    for x in (-110,110):screw(x,0,15,6)

    part('shuttle_body',268,514)
    plate(244,490,42)
    box(0,0,2,192,444,8,28,gun,3)
    box(0,0,10,182,434,2,24,deep,.8)
    for x in (-68,68):
        box(x,0,12,11,422,9,5,steel,4)
    for y in (-208,208):
        box(0,y,12,161,18,12,6,steel,3)
        box(0,y,24,54,12,4,4,amber,1.6)
    for side in (-1,1):
        for i in range(-19,20):
            box(side*105,i*10,2,13 if i%5==0 else 6,1.8,1,.7,orange if not i else ink,.3)
    part('shuttle_car',194,90)
    box(0,0,-6,176,76,13,14,steel,4)
    box(0,0,6,168,70,6,12,gun,2)
    for x in (-73,73):
        for y in (-23,23):screw(x,y,12,4)
    box(0,0,12,124,60,9,14,green,4)
    for i in range(-2,3):box(0,i*10,21,99,5,3,2.4,steel,1.4)
    for x in (-75,75):box(x,0,12,13,6,2,2,orange,.8)

    part('torsion_body',324,514)
    plate(300,490,48)
    box(0,0,2,274,444,4,40,gun,1.9)
    box(0,0,6,267,437,2,37,coal,.85)
    for i in range(-10,11):
        a=-90+i*2.1
        x,y=polar(330,a)
        box(x,124+y,8,2,13 if i%5==0 else 6,1,.7,orange if i%5==0 else ink,.4,a+90)
    for sign in (-1,1):
        x,y=polar(255,-90+sign*28)
        disc(12,8,10,black,2,x,y+124)
        screw(x,y+124,18,7)
    disc(91,8,5,deep,2,0,124)
    ring(91,3,13,3,steel,1,0,124)
    points=[]
    for i in range(897):
        a=i*pi/64
        r=18+66*i/896
        points.append((r*cos(a),124+r*sin(a),17))
    wire('Flat spiral spring',points,6.4,brass)
    part('torsion_arm',88,376)
    box(0,0,0,32,302,8,15,steel,3)
    box(0,0,8,19,267,4,8,gun,1.8)
    box(0,0,12,4,176,1,1,orange,.4)
    disc(36,6,10,black,3,0,-142)
    disc(33,15,13,orange,6,0,-142)
    for r in (14,18,22):ring(r,1.4,28,.6,amber,.25,0,-142)
    part('torsion_hub',62)
    hub(26,0,m=turned)

def stick():
    part('stick_body',310)
    roundbase(143)
    ring(133,6,1,4,steel,1.3)
    ring(128,17,2,3,black,.75)
    ring(111,4,1,6,amber,1)
    disc(107,1,2,deep)
    for i in range(5):
        bead(100-i*15,7.4,5+i,rubber)
    part('stick_boot',132)
    disc(63,0,6,coal,2)
    bead(54,7,5,rubber)
    bead(41,7,7,gun)
    disc(35,7,6,deep,2)
    part('stick_cap',124)
    disc(56,-6,11,black,4)
    ring(55,6,2,6,bright,2)
    disc(51,4,7,amber,3)
    disc(48,10,8,orange,3.8)
    disc(42,18,2,coal,.9)
    ring(39,2,20,1.5,black)
    for i in range(-4,5):
        for j in range(-4,5):
            if i*i+j*j<=18:disc(2.5,20,1.6,rubber,.65,i*8,j*8,n=16)

def bolt():
    part('bolt_body',160,366)
    box(0,0,-18,124,348,29,38,steel,12)
    box(0,0,8,111,329,11,32,gun,5)
    box(0,0,19,99,314,3,27,black,1.4)
    box(-23,10,22,37,207,3,18,gun,1.3)
    box(0,-71,22,85,44,3,19,gun,1.3)
    box(-23,10,25,31,200,1,15,deep,.4)
    box(0,-71,25,76,34,1,16,deep,.4)
    for i in range(16):box(-23,90-i*9,26,23,4,3,1,steel,1.3,-11)
    for i in range(7):box(0,-103-6*i,22,67,3,1.3,1,gun,.52)
    logo(0,134,22,13,orange)
    text('S P R I N G',19,16,22.2,9,ink,90)
    for x in (-1,1):screw(39*x,113,22,4)
    part('bolt_pin',74)
    disc(32,-5,10,black,2)
    disc(30,3,10,orange,4)
    hub(21,12,m=turned)

def bubbles():
    part('pop_body',320)
    plate(294,294,35)
    box(0,0,2,269,269,3,22,gun,1.3)
    box(0,0,5,264,264,1,21,rubber,.45)
    for label,m in [('ivory',ivory),('orange',orange),('slate',green)]:
        for down in (True,False):
            part('pop_'+label+('_in' if down else '_out'),100)
            ring(48,8,-2,7,black,1.4)
            bead(44,2,5,gun)
            bead(40,2,5,m)
            profile=[(.01,-29),(40,-29),(40,3)]
            for i in range(1,33):
                a=i*pi/64
                profile.append((max(.01,40*cos(a)),3+(-26 if down else 27)*sin(a)))
            lathe(profile,m,smooth=True)

def rolls():
    part('rolls_body',332,316)
    plate(309,286,37)
    for x in (-88,0,88):
        box(x,0,2,84,223,4,15,gun,1.8)
        box(x,0,6,79,215,2,13,bright,.9)
        box(x,0,8,76,212,1,12,deep,.45)
        for s in (-1,1):box(x,s*116,2,26,3,1.6,1,orange if not x else steel,.65)
    for i in range(12):
        part('roll_%02d'%i,80,212)
        # Turn a ribbed barrel around its physical axle, not a translated strip.
        pts=[]
        for j in range(20):
            for offset,r in ((0,93),(.12,93),(.20,98),(.9,98)):
                pts.append(polar(r,(j+offset+i/12)*18))
        ob=extrude('Fluted barrel',pts,0,0,-72,68,steel,.85)
        ob.rotation_euler.y=pi/2
        ob.location.x=-34*scale

dial()
slide()
key()
spinner()
gears()
ratchet()
rotary()
pendulum()
selectors()
custom_dials()
compression()
stick()
bolt()
bubbles()
rolls()
render()

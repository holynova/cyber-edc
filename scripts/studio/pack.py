"""Convert our Cycles passes to mobile textures, preserving 4 px per ToyView unit."""
from pathlib import Path
from PIL import Image, ImageFilter, ImageEnhance, ImageChops

root=Path.cwd()
src=root/'.audit'/'studio'
dst=root/'app'/'src'/'main'/'assets'/'parts'
dst.mkdir(parents=True,exist_ok=True)
res=root/'app'/'src'/'main'/'res'
(res/'drawable-nodpi').mkdir(exist_ok=True)
names='''dial_base dial_grip dial_index slide_body slide_tab key_body key_cap spinner spinner_hub
gear_body ratchet_body ratchet_wheel pawl ratchet_hub return_body return_plate return_stop
pendulum_body pendulum_rod pendulum_pivot pendulum_bob selector_rail selector_cap_2 selector_cap_4 fly_grip recoil_grip
press_body press_handle shuttle_body shuttle_car torsion_body torsion_arm torsion_hub
stick_body stick_boot stick_cap bolt_body bolt_pin pop_body rolls_body'''.split()
names += [f'gear_{r}_{n}' for r,ns in [(88,[12,16,20,24]),(66,[9,12,15,18])] for n in ns]
names += [f'pop_{color}_{side}' for color in ('ivory','orange','slate') for side in ('in','out')]
names += ['roll_%02d'%i for i in range(12)]
names += ['coil_'+str(n) for n in range(48,353,16)]
def render(name):
    im=Image.open(src/(name+'.png')).convert('RGBA')
    r,g,b,a=im.split()
    assert a.getbbox() and a.getextrema()==(0,255), name
    left,top,right,bottom=a.getbbox()
    if min(left,top,im.width-right,im.height-bottom)<3: print('Check border:',name,a.getbbox(),im.size)
    im=ImageEnhance.Color(im).enhance(1.10)
    im=ImageEnhance.Contrast(im).enhance(1.09)
    im.putalpha(a)
    # A contact shadow travels with each part. Keep the center at the camera origin.
    if not name.startswith(('roll_', 'pop_', 'coil_')) or name=='pop_body':
        outer=name.endswith(('_body','_base')) or name=='spinner'
        pad=96 if outer else 48
        layer=Image.new('RGBA',(im.width+2*pad,im.height+2*pad))
        for blur,dy,opacity in ([(37,37,.82),(12,10,.8)] if outer else [(18,14,.76),(6,6,.78)]):
            alpha=Image.new('L',layer.size)
            alpha.paste(a,(pad,pad+dy))
            alpha=alpha.filter(ImageFilter.GaussianBlur(blur)).point(lambda v:v*opacity)
            layer.putalpha(ImageChops.screen(layer.getchannel('A'),alpha))
        layer.alpha_composite(im,(pad,pad))
        im=layer
    im.save(dst/(name+'.webp'),quality=94,method=5,exact=True)
    return im
if __name__=='__main__':
    for name in names:
        dest=dst/(name+'.webp')
        if not dest.exists() or dest.stat().st_mtime<max(Path(__file__).stat().st_mtime,(src/(name+'.png')).stat().st_mtime):
            print('Packing',name,flush=True)
            render(name)
    # Adaptive icon has its own safe margin. Pair the machined base with the enamel key.
    icon=Image.new('RGBA',(864,864))
    for name,size in [('dial_base',552),('key_cap',386)]:
        im=Image.open(dst/(name+'.webp')).resize((size,size),Image.Resampling.LANCZOS)
        icon.alpha_composite(im,((864-size)//2,)*2)
    icon.resize((432,432),Image.Resampling.LANCZOS).save(res/'drawable-nodpi'/'launcher_part.webp',quality=96)
    print(len(names),'parts')

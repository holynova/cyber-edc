'use strict';
const $ = s => document.querySelector(s);
const toys = [
  ['分档旋钮','Dial','沿圆周拖动旋钮','Drag to turn the dial','dial_base dial_grip dial_index',350],
  ['磁吸推牌','Slider','上下拖动，试试五个档位','Slide up or down between stops','slide_body slide_tab',420],
  ['机械按键','Button','按下，再松手','Press and release','key_body key_cap',338],
  ['指尖陀螺','Spinner','甩一下，让它自由旋转','Flick to spin','spinner spinner_hub',340],
  ['单向棘轮','Ratchet','顺时针转动棘轮','Turn clockwise','ratchet_body ratchet_wheel ratchet_hub pawl',350]
];
const canvas = $('#toy'), images = {}, tau = 2*Math.PI;
const position = [3,2,0,0,0];
let selected = 0, sound = true, english = new URLSearchParams(location.search).get('lang') === 'en';
let drag, frame, angularSpeed, last;
const sounds = ['tick','snap','clack','tick','tick'].map(n=> new Audio('media/'+n+'.wav'));
function draw(target,id,pos) {
  const c = target.getContext('2d'), w = target.width, k = w/toys[id][5];
  c.setTransform(k,0,0,k,w/2,w/2);
  c.clearRect(-w/k/2,-w/k/2,w/k,w/k);
  function part(name,x=0,y=0,angle=0) {
    const img = images[name];
    if(!img?.naturalWidth) return;
    c.save(); c.translate(x,y); c.rotate(angle);
    c.drawImage(img,-img.naturalWidth/8,-img.naturalHeight/8,img.naturalWidth/4,img.naturalHeight/4);
    c.restore();
  }
  const hot='#ff7546';
  if(id===0) {
    part('dial_base');
    for(let i=0;i<24;i++){
      c.save(); c.rotate(i*tau/24);
      c.fillStyle = i===pos ? hot : i%4 ? '#a1a2a4' : '#faf9f1';
      c.fillRect(-1,-129,2,i%4?6:12); c.restore();
    }
    part('dial_grip');
    c.save(); c.rotate(pos*tau/24); part('dial_index',0,-75); c.restore();
    c.textAlign='center'; c.fillStyle='#fffdf6'; c.font='500 36px Helvetica Neue,Arial';
    c.fillText(String(pos+1).padStart(2,'0'),0,7);
    c.fillStyle=hot; c.font='bold 10px system-ui'; c.fillText(english?'STEP':'分档',0,25);
  } else if(id===1) {
    part('slide_body');
    for(let i=0;i<5;i++){
      const y = (i-2)*52.5;
      c.fillStyle='#141416'; c.beginPath(); c.arc(0,y,6,0,tau); c.fill();
      c.fillStyle = i===pos ? hot : '#827e75';
      c.fillRect(-116,y,10,2); c.font='bold 12px monospace'; c.fillText('0'+(i+1),112,y+4);
    }
    part('slide_tab',0,(pos-2)*52.5);
  } else if(id===2) {
    part('key_body'); c.save(); c.scale(1-pos*.055,1-pos*.055); part('key_cap',0,4*pos); c.restore();
  } else if(id===3) {
    part('spinner',0,0,pos*tau/24); part('spinner_hub');
  } else {
    part('ratchet_body'); part('ratchet_wheel',0,0,pos*tau/24);
    part('ratchet_hub'); part('pawl',-30,-114);
  }
}
function paint(){draw(canvas,selected,position[selected])}
function labels(){
  const t=toys[selected];
  $('#hint').textContent=t[2+Number(english)];
  $('#picker').ariaLabel=english?'Try a toy':'选择玩具';
  $('#sound').ariaLabel=english?'Sound':'音效';
  canvas.ariaLabel=t[+english]+(english?' · Arrows or Space':' · 方向键或空格操作');
  $('#picker').querySelectorAll('button').forEach((button,i)=>{
    button.ariaPressed=String(i===selected);
    button.querySelector('span').textContent=toys[i][+english];
    draw(button.firstChild,i,[3,2,0,0,0][i]);
  });
  paint();
}
function translate(){
  document.documentElement.lang=english?'en':'zh-CN';
  $('#lang').textContent=english?'中文':'EN';
  document.querySelectorAll('[data-en]').forEach(e=>{
    e.dataset.zh??=e.innerHTML;
    e.innerHTML=english?e.dataset.en:e.dataset.zh;
  });
  $('.scan').ariaLabel=english?'QR code':'手机扫码下载';
  labels();
}
function stop(){
  cancelAnimationFrame(frame); drag=null; angularSpeed=0;
  position[2]=0;
}
toys.forEach((t,i)=>{
  const b=document.createElement('button');
  b.innerHTML='<canvas width="210" height="210" aria-hidden="true"></canvas><span></span>';
  b.onclick=()=>{stop(); selected=i; labels()};
  $('#picker').append(b);
  Promise.all(t[4].split(' ').map(name=>{
    const img=images[name]=new Image();
    img.src='media/'+name+'.webp';
    return img.decode();
  })).then(labels).catch(()=>{b.disabled=true; if(i===selected) $('#hint').textContent=english?'Reload to retry':'加载失败，请刷新重试'});
});
translate();
$('#lang').onclick=()=>{
  english=!english;
  history.replaceState(null,'',(english?'?lang=en':'/')+location.hash);
  translate();
};
$('#sound').onclick=()=>{$('#sound').ariaPressed=String(sound=!sound)};
function set(value){
  const prev=position[selected];
  if(selected===1) value=Math.max(0,Math.min(4,value));
  else value=(value%24+24)%24;
  if(value===prev)return;
  position[selected]=value;
  if(sound && (selected!==3 || Math.floor(prev/4)!==Math.floor(value/4))){
    const a=sounds[selected]; a.currentTime=0; a.play().catch(()=>{});
  }
  paint();
}
function coast(t){
  const dt=Math.min(50,t-last); last=t;
  set(position[3]+angularSpeed*dt);
  angularSpeed*=Math.exp(-dt/820);
  if(Math.abs(angularSpeed)>.0007) frame=requestAnimationFrame(coast);
}
function spin(speed){
  angularSpeed=Math.max(-.09,Math.min(.09,speed));
  last=performance.now(); frame=requestAnimationFrame(coast);
}
function point(e){
  const r=canvas.getBoundingClientRect();
  const x=(e.clientX-r.left)/r.width-.5, y=(e.clientY-r.top)/r.height-.5;
  return {a:Math.atan2(x,-y)*24/tau,y,t:e.timeStamp};
}
canvas.onpointerdown=e=>{
  if(drag || e.button!==0) return;
  stop(); canvas.setPointerCapture(e.pointerId);
  drag={...point(e),id:e.pointerId,value:position[selected]};
  if(selected===2)set(1);
};
canvas.onpointermove=e=>{
  if(e.pointerId!==drag?.id)return;
  const p=point(e), delta=(p.a-drag.a+36)%24-12;
  if(selected===1)set(Math.round(2+p.y*8));
  else if(selected!==2){
    drag.value+=selected===4?Math.max(0,delta):delta;
    if(selected===3)angularSpeed=.65*angularSpeed+.35*delta/Math.max(4,p.t-drag.t);
    set(selected===3?drag.value:Math.round(drag.value));
  }
  Object.assign(drag,p);
};
canvas.onlostpointercapture=e=>{
  if(e.pointerId!==drag?.id)return;
  if(selected===2)set(0);
  if(selected===3 && e.timeStamp-drag.t<110)spin(angularSpeed);
  drag=null;
};
canvas.onkeydown=e=>{
  if(!['ArrowDown','ArrowUp','ArrowLeft','ArrowRight',' '].includes(e.key))return;
  e.preventDefault();
  const dir=['ArrowLeft','ArrowUp'].includes(e.key)?-1:1;
  if(selected===2)set(1);
  else if(selected===3){stop();spin(.035*dir)}
  else if(selected!==4||dir>0)set(position[selected]+dir);
};
canvas.onkeyup=canvas.onblur=()=>{if(selected===2)set(0)};
document.addEventListener('visibilitychange',()=>{if(document.hidden){stop();paint();$('video').pause()}});

const modal=$('#share-card'), url=$('link[rel=canonical]').href;
const statusText=msg=>{$('output').textContent=msg};
function openShare(sharing){
  modal.classList.toggle('sharing',sharing);
  $('#share-title').textContent=sharing?(english?'Share Cyber EDC':'分享赛博 EDC'):(english?'Open on your phone':'手机扫码下载');
  statusText('');
  modal.showModal();
}
$('.scan').onclick=()=>openShare(false);
$('#share').onclick=()=>openShare(true);
modal.onclick=e=>{
  const r=modal.getBoundingClientRect();
  if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)modal.close();
};
$('#copy').onclick=async()=>{
  try{await navigator.clipboard.writeText(url);statusText(english?'Copied':'链接已复制')}
  catch{statusText(url)}
};
$('#save').onclick=()=>statusText(english?'Download requested':'已请求保存图片');
for(const img of modal.querySelectorAll('img'))img.onerror=()=>statusText(english?'Image unavailable. Copy the link instead.':'图片加载失败，可复制链接');
if(navigator.share){
  $('#native').hidden=false;
  $('#native').onclick=async()=>{
    const data={title:'Cyber EDC',url};
    try{
      const res=await fetch('share-card.png');
      if(res.ok){
        const files=[new File([await res.blob()],'Cyber-EDC.png',{type:'image/png'})];
        if(navigator.canShare?.({files})) data.files=files;
      }
      await navigator.share(data);
      statusText(english?'Shared':'已分享');
    }catch(e){statusText(e.name==='AbortError'?(english?'Cancelled':'已取消'):(english?'Copy the link or save the PNG':'请复制链接或保存分享图'))}
  };
}

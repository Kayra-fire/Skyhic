import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.sound.sampled.*;

public class SkyBlock extends JPanel {
    static final java.util.LinkedHashSet<String> unlockedAchievements=new java.util.LinkedHashSet<>();
    record Block(int x,int y,int z) {}
    record Vec(double x,double y,double z) {}
    record Face(Vec[] v, Color color, double depth) {}
    record Hit(Block block, Block previous) {}
    BlockStore blocks = new BlockStore();
    Set<Block> openDoors = new HashSet<>();
    boolean crouching;
    boolean creative=false, flying=false;
    int health=100, damageFlash=0;
    int armor=100, xp=0, credits=0, kills=0, ultKills=0, intro=0, rocketAmmo=5, classCooldown=0;
    boolean practice=false; double spawnX,spawnY,spawnZ; int flash=0; String attacker="";
    boolean showTab=false, matchOver=false; int matchSeconds=25*60, deathAnim=0, howlTicks=900, achieveTicks=0; String achieveText=""; long matchStart=System.nanoTime();
    static final int SWORD=78, ROSE=79, WHIP=80;
    int heroLevel=1, upgrade=0, abilityWait=0; boolean abilityBought=false; int level(){return heroLevel;} int maxHealth(){return 100+Math.min(20,level()-1)*5;}
    int scaled(int n){return (int)Math.round(n*(1+Math.min(20,level()-1)*.04+upgrade*.10));}
    void reward(){kills++;ultKills++;xp+=100;credits+=100;health=Math.min(maxHealth(),health+12);if(kills==1)unlock("İlk Kan — İlk rakibini indir.");if(ultKills==5){flash=45;chat("[SKYhic] Ultin hazır! X");}if(mobRandom.nextInt(8)==0){stock[37]++;chat("[Ödül] Nadir elmas!");}}
    void loadout(){survivalStart();int t=new int[]{SWORD,70,ROSE,BAZOOKA}[skinId];stock[t]=1;slots[0]=t;slots[1]=EMPTY;if(practice){stock[72]=1;slots[2]=72;}selected=0;rocketAmmo=5;stock[ROCKET]=5;iceCharges=3;if(skinId==3)stock[WHIP]=1;}
    void classAttack(){if(classCooldown>0)return;int t=active();int dmg=t==SWORD?24:t==ROSE?15:t==WHIP?22:t==70?18:0;if(dmg==0)return;double range=t==SWORD?3:t==WHIP?4:t==ROSE?5:8;classCooldown=t==70?48:t==ROSE?35:t==WHIP?32:30;swing=1;sound(t==70||t==ROSE?5:1);boolean hit=net!=null&&net.attack(this,range,scaled(dmg));if(!hit&&aimMob(range)){hitMob(targetMob,scaled(dmg));hit=true;if(t==70)targetMob.frozen=80;}if(hit&&t==ROSE)health=Math.min(maxHealth(),health+7);if(t==70)leaveIce();}
    int[][] markets(){return practice?new int[][]{{21,7}}:new int[][]{{65,65},{150,146},{245,225}};}
    boolean marketProtected(Block b){if(!village&&!practice)return false;for(int[] m:markets())if(Math.abs(b.x()-m[0])<=5&&Math.abs(b.z()-m[1])<=4&&b.y()>=-4&&b.y()<=9)return true;return false;}
    boolean nearMarket(){for(int[] m:markets())if(Math.hypot(x-m[0]-.5,z-m[1]-.5)<6&&Math.abs(y-1)<4)return true;return false;}
    boolean pay(int cost){if(credits<cost){chat("[SALE] Yetersiz kredi.");return false;}credits-=cost;return true;}
    JDialog marketDialog; int iceVisual=0, stunned=0; long iceReady=0;
    void buyWeapon(){if(marketDialog!=null||dead)return;leftHeld=false;keys.clear();releaseMouse();sound(6);marketDialog=new JDialog(frame,"KARANLIK PAZAR",false);marketDialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);marketDialog.addWindowListener(new WindowAdapter(){public void windowClosed(WindowEvent e){marketDialog=null;keys.clear();captureMouse();requestFocusInWindow();}});refreshMarket();marketDialog.setSize(710,520);marketDialog.setLocationRelativeTo(this);marketDialog.setVisible(true);}
    void refreshMarket(){if(marketDialog==null)return;JPanel root=new JPanel(new BorderLayout(12,12));root.setBackground(new Color(23,19,29));root.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));JLabel header=new JLabel("<html><center>KARANLIK PAZAR<br><small>Hm hm... &nbsp; Kredi: "+credits+" &nbsp; | &nbsp; Elmas: "+stock[37]+"</small></center></html>",SwingConstants.CENTER);header.setFont(new Font("Serif",Font.BOLD,27));header.setForeground(new Color(230,198,128));root.add(header,BorderLayout.NORTH);JTabbedPane tabs=new JTabbedPane();String[] abilities={"Kalkan darbesi","Buz eldiveni","Dikenli lanet","Bomba"};String[] titles={"Elmas takası","Seviye yükselt","Silah güçlendir",abilities[skinId],"5 mühimmat","Zırh yenile","Kazma","Işın kılıcı"};int[] prices={0,100+75*(heroLevel-1),200+100*upgrade,350,100,150,180,300};for(int group=0;group<3;group++){JPanel panel=new JPanel(new GridLayout(0,2,12,12));panel.setBackground(new Color(23,19,29));for(int n: new int[][]{{3,4,5,6,7},{1,2},{0}}[group]){if(n==7&&skinId!=0||n==4&&skinId!=1&&skinId!=3)continue;final int k=n;boolean owned=n==3&&abilityBought||n==6&&stock[72]>0||n==7&&stock[SABER]>0||n==1&&heroLevel>=21||n==2&&upgrade>=5;String detail=n==3&&skinId==1?"20 hasar • 2 sn stun • 5 blok itme":n==1?"+5 can / +%4 hasar":n==2?"+%10 hasar":n==0?"1 elmas = 150 kredi":"Sınıf ekipmanı";JButton card=new JButton("<html><center><b>"+titles[n]+"</b><br><small>"+detail+"</small><br>"+(owned?"SAHİPSİN":n==0?"TAKAS":prices[n]+" kredi")+"</center></html>");card.setFont(new Font("Serif",Font.BOLD,19));card.setBackground(new Color(48,39,55));card.setForeground(credits>=prices[n]?new Color(230,198,128):new Color(232,111,111));card.setBorder(BorderFactory.createLineBorder(new Color(125,99,61),2));card.setEnabled(!owned&&(n==0?stock[37]>0:credits>=prices[n]));if(n==3&&skinId==1)card.setIcon(new ImageIcon(iceIcon()));card.addActionListener(e->{if(dead||!nearMarket()){marketDialog.dispose();return;}purchase(k);refreshMarket();});panel.add(card);}tabs.addTab(new String[]{"Ekipman","Geliştirme","Takas"}[group],panel);}root.add(tabs);JButton close=menu("PAZARDAN AYRIL");close.addActionListener(e->marketDialog.dispose());root.add(close,BorderLayout.SOUTH);root.registerKeyboardAction(e->marketDialog.dispose(),KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0),JComponent.WHEN_IN_FOCUSED_WINDOW);marketDialog.setContentPane(root);marketDialog.revalidate();marketDialog.repaint();}
    void purchase(int n){int before=credits;switch(n){case 0->{if(stock[37]>0){stock[37]--;credits+=150;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}}case 1->{if(heroLevel<21&&pay(100+75*(heroLevel-1))){heroLevel++;health=Math.min(maxHealth(),health+5);unlock("Pazar Ustası — Marketten ilk eşyanı al.");}}case 2->{if(upgrade<5&&pay(200+100*upgrade)){upgrade++;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}}case 3->{if(!abilityBought&&pay(350)){abilityBought=true;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}}case 4->{if(pay(100)){stock[ROCKET]+=5;rocketAmmo=5;if(skinId==3)slots[0]=BAZOOKA;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}}case 5->{if(pay(150)){armor=100;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}}case 6->{if(stock[72]==0&&pay(180)){stock[72]=1;for(int i=0;i<8;i++)if(slots[i]==EMPTY){slots[i]=72;break;}unlock("Pazar Ustası — Marketten ilk eşyanı al.");}else chat("[Pazar] Kazman zaten var ya da kredin yetmiyor.");}case 7->{if(skinId==0&&stock[SABER]==0&&pay(300)){stock[SABER]=1;slots[3]=SABER;selected=3;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}else if(skinId==1&&pay(280)){stock[70]=Math.max(stock[70],1);if(slots[2]==EMPTY)slots[2]=70;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}else if(skinId==2&&pay(280)){stock[ROSE]=Math.max(stock[ROSE],1);if(slots[2]==EMPTY)slots[2]=ROSE;unlock("Pazar Ustası — Marketten ilk eşyanı al.");}else if(skinId==3&&pay(220)){stock[WHIP]=1;stock[ROCKET]+=2;unlock("Pazar Ustası — Marketten ilk eşyanı al.");} else chat("[Pazar] Sınıf ekipmanı zaten sende ya da kredin yetmiyor.");}}if(credits!=before)sound(5);}
    java.awt.image.BufferedImage iceIcon(){var im=new java.awt.image.BufferedImage(84,84,2);Graphics2D g=im.createGraphics();glove(g,42,42,1);g.dispose();return im;}
    void glove(Graphics2D g,double x,double y,double scale){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.scale(scale,scale);poly(t,new Color(23,43,88),-23,-8,17,-8,17,38,-23,38);poly(t,new Color(53,122,184),-27,-29,22,-29,22,9,-27,9);poly(t,new Color(105,208,246),-27,-29,-12,-39,35,-39,22,-29);poly(t,new Color(31,77,140),22,-29,35,-39,35,-1,22,9);for(int i=0;i<4;i++){int a=-23+i*11;poly(t,new Color(161,239,255),a,-27,a+5,-46,a+10,-27,a+6,-12,a,-12);}poly(t,new Color(81,172,230),-34,-17,-22,-22,-22,3,-34,8);t.dispose();}
    boolean iceClear(double a,double b,double c){double dx=a-x,dy=b-y-eye(),dz=c-z;for(double t=.08;t<1;t+=.08){double xx=x+dx*t,yy=y+eye()+dy*t,zz=z+dz*t;if(inside(new Block((int)Math.floor(xx),(int)Math.floor(yy),(int)Math.floor(zz)),xx,yy,zz))return false;}return true;}
    void icePunch(){if(System.nanoTime()<iceReady||stunned>0)return;iceReady=System.nanoTime()+10_000_000_000L;abilityWait=625;iceVisual=24;swing=1;sound(5);for(Mob m:mobs){double dx=m.x-x,dz=m.z-z,d=Math.hypot(dx,dz);if(m.hp<=0||d>4||d<.01||Math.abs(m.y-y)>2||dx*Math.sin(yaw)+dz*Math.cos(yaw)<d*.55||!iceClear(m.x,m.y+1,m.z))continue;hitMob(m,scaled(20));m.frozen=125;if(m.training)continue;for(int i=0;i<50;i++){double a=m.x+dx/d*.1,c=m.z+dz/d*.1;if(mobSolid(a,m.y,c))break;m.x=a;m.z=c;}}if(net!=null)net.iceAttack(this);}
    void receiveIce(double dx,double dz,int dmg){damage(dmg,"Buz eldiveni tarafından öldün.");if(dead)return;stunned=125;clearMotion();keys.clear();for(int i=0;i<50;i++){double a=x+dx*.1,c=z+dz*.1;if(collides(a,y,c))break;x=a;z=c;}iceVisual=24;}
    void ability(){if(!abilityBought||stunned>0)return;if(skinId==1){icePunch();return;}if(abilityWait>0)return;abilityWait=625;int dmg=new int[]{18,16,12,28}[skinId];double range=skinId==3?5:4;for(Mob m:mobs){double dx=m.x-x,dz=m.z-z,d=Math.hypot(dx,dz);if(m.hp<=0||d>range||Math.abs(m.y-y)>2)continue;hitMob(m,scaled(dmg));if(skinId==1)m.frozen=100;if(skinId==2)health=Math.min(maxHealth(),health+5);if(!m.training&&(skinId==0||skinId==1)){for(int i=0;i<12;i++){double a=m.x+dx/Math.max(.1,d)*.13,c=m.z+dz/Math.max(.1,d)*.13;if(mobSolid(a,m.y,c))break;m.x=a;m.z=c;}}}if(skinId==0)armor=Math.min(100,armor+15);if(net!=null)net.attack(this,range,scaled(dmg));sound(skinId==3?4:5);chat("[Yetenek] "+new String[]{"Kalkan darbesi","Buz eldiveni","Dikenli lanet","Bomba"}[skinId]);}
    void beginIntro(){spawnX=x;spawnY=y;spawnZ=z;intro=400;releaseMouse();}
    void introTick(){
        if(intro>160){intro--;return;}
        double t=(160-intro)/159.0, e=t*t*(3-2*t), a=t*1.7;
        double cx=spawnX,cz=spawnZ,rad=24*(1-e)+3;
        x=cx+Math.sin(a)*rad;z=cz+Math.cos(a)*rad;y=spawnY+24*(1-e)+3;
        yaw=Math.atan2(cx-x,cz-z);pitch=.68*(1-e)+.15;
        if(--intro==0){x=spawnX;y=spawnY;z=spawnZ;pitch=.1;keys.clear();matchStart=System.nanoTime();captureMouse();}
    }

    double fallPeak=1;
    long lastSpace=0;
    String deathReason="Boşluğa düştün.";
    void damage(int amount,String reason){
        if(creative||dead||amount<=0)return;
        int absorbed=Math.min(armor,amount/2);armor-=absorbed;health=Math.max(0,health-(amount-absorbed));damageFlash=22;sound(1);
        if(health==0)die(reason);
    }
    void die(String reason){if(dead)return;dead=true;bladeFlying=false;health=0;deathReason=reason;deathAnim=90;chat("[Ölüm] "+(reason.contains("Patlama")?playerName+" kendi havai fişek gösterisine dönüştü.":reason.contains("Düşme")?playerName+" yer çekimiyle tartıştı ve kaybetti.":playerName+" boşluğa ücretsiz bilet aldı."));deaths++;flying=false;keys.clear();releaseMouse();}
    void changeMode(){if(!practice)return;creative=!creative;flying=false;health=maxHealth();armor=100;damageFlash=0;fallPeak=y;vy=0;lastSpace=0;}
    void resetVitals(){stunned=0;clearMotion();knockX=0;knockZ=0;health=maxHealth();armor=100;damageFlash=0;flying=false;fallPeak=y;lastSpace=0;}

    record Shape(double x,double y,double z,double w,double h,double d) {}
    double eye(){return sliding>0?.58:crouching?1.05:1.6;}
    double body(){return sliding>0?.75:crouching?1.25:height;}
    java.util.List<Shape> shapes(Block b){
        Integer t=blocks.get(b); if(t==null)return java.util.List.of();
        if(t==5)return java.util.List.of(openDoors.contains(b)?new Shape(0,0,0,.16,1,1):new Shape(0,0,0,1,1,.16));
        if(t==57)return java.util.List.of(new Shape(.08,0,.08,.84,.78,.84));
        if(t==7)return java.util.List.of(new Shape(0,0,0,1,.5,1),new Shape(0,.5,.5,1,.5,.5));
        return java.util.List.of(new Shape(0,0,0,1,1,1));
    }
    boolean inside(Block b,double a,double c,double d){
        for(Shape q:shapes(b))if(a>=b.x()+q.x()&&a<b.x()+q.x()+q.w()&&c>=b.y()+q.y()&&c<b.y()+q.y()+q.h()&&d>=b.z()+q.z()&&d<b.z()+q.z()+q.d())return true;
        return false;
    }
    final java.util.concurrent.ExecutorService audio=java.util.concurrent.Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"game-audio");t.setDaemon(true);return t;});
    void sound(int kind){
        audio.execute(()->{try{
            AudioFormat fmt=new AudioFormat(22050,8,1,true,false);
            int n=kind==8?11000:kind==7?2000:kind==5?7200:kind==4?9500:kind==3?4000:kind==2?1300:kind==1?3000:2200; byte[] data=new byte[n];Random r=new Random();
            double freq=kind==4?.025:kind==3?.08:kind==2?.055:kind==1?.19:.105;
            for(int i=0;i<n;i++)if(kind==8){double t=i/22050.0;data[i]=(byte)((Math.sin(2*Math.PI*(420*t-120*t*t))*42+Math.sin(2*Math.PI*(210*t))*18)*Math.exp(-i/9000.0));}else if(kind==7){data[i]=(byte)((Math.sin(i*.15)*38+(r.nextDouble()-.5)*160)*Math.exp(-i/290.0));}else if(kind==5){double t=i/22050.0;data[i]=(byte)((Math.sin(2*Math.PI*(180*t+850*t*t))*70+Math.sin(2*Math.PI*(360*t+1700*t*t))*22)*Math.sin(Math.PI*i/n));}else if(kind==3){double t=i/22050.0;data[i]=(byte)((Math.sin(2*Math.PI*(150*t+500*t*t))*45+(r.nextDouble()-.5)*105)*Math.exp(-i/1300.0));}else data[i]=(byte)((Math.sin(i*freq)*30+(r.nextDouble()-.5)*(kind==4?180:kind==1?110:65))*Math.exp(-i/(kind==4?2400.0:kind==3?1000.0:kind==1?680.0:360.0)));
            try(SourceDataLine line=AudioSystem.getSourceDataLine(fmt)){line.open(fmt);line.start();line.write(data,0,data.length);line.drain();}
        }catch(Exception ignored){}});
    }
    void placeSound(){sound(0);}
    int selected=0;
    int[] slots={0,1,2,3,4,5,6,64};
    int active(){return slots[selected];}
    final int[] stock=new int[81];
    static final int UZI=77;
    boolean sprint=false,leftHeld=false; long lastW=0; int sliding=0,dash=0,dashWait=0,dashDir=1,slideWait=0,breakTicks=0,gunFlash=0; double slideYaw; Block mining=null;
    void clearMotion(){climbTick=0;sprint=false;leftHeld=false;lastW=0;sliding=dash=dashWait=slideWait=breakTicks=gunFlash=0;mining=null;}
    void randomVillageSpawn(){if(!village)return;for(int i=0;i<800;i++){double a=mobRandom.nextInt(villageSize)+.5,c=mobRandom.nextInt(villageSize)+.5;if(!collides(a,1,c)&&collides(a,.92,c)&&!mobOccupied(a,1,c)){x=a;y=1;z=c;vy=0;fallPeak=y;grounded=true;return;}}}
    void shootUzi(){if(cooldown>0||!owned(UZI))return;if(!creative&&stock[ROCKET]==0){chat("[Uzi] Mühimmat yok!");cooldown=20;return;}if(!creative)stock[ROCKET]--;shots++;cooldown=5;gunFlash=3;swing=1;sound(7);if(net!=null&&net.attack(this,12,scaled(6)))return;if(aimMob(12))hitMob(scaled(6));}
    void miningTick(){if(!leftHeld||!owned(active())||(active()!=EMPTY&&active()>=60)){mining=null;breakTicks=0;return;}Hit h=ray();if(h==null||( !Objects.equals(blocks.get(h.block()),57)&&aimMob(3))){mining=null;breakTicks=0;return;}Block b=h.block();if(marketProtected(b)){mining=null;breakTicks=0;return;}if(!creative&&hardBlock(blocks.get(b))){mining=null;breakTicks=0;return;}if(!b.equals(mining)){mining=b;breakTicks=0;}breakTicks++;if(breakTicks%10==1){swing=1;sound(2);}if(breakTicks>=(Objects.equals(blocks.get(b),57)?35:95)){Integer t=blocks.remove(b);if(t!=null&&t==57){if(active()==EMPTY)chestLoot(b);}else drop(b,t);openDoors.remove(b);if(t!=null&&t==5){Block other=new Block(b.x(),b.y()+1,b.z());if(!Objects.equals(blocks.get(other),5))other=new Block(b.x(),b.y()-1,b.z());if(Objects.equals(blocks.get(other),5)){blocks.remove(other);openDoors.remove(other);}}sound(1);mining=null;breakTicks=0;}}
    record Drop(int type,double x,double y,double z,double vy,int age){}
    final java.util.List<Drop> drops=new ArrayList<>();
    int modelId=0;
    boolean regenerate=false;
    int villageSize=300; String playerName="Oyuncu"; int skinId=0; final String[] skinNames={"Şövalye","Kara Buz Kralı","Bataklık Cadısı","Bazukaman"}; ArenaNet net; int iceCharges=0; long lootAt=0; boolean removed(int t){return t==69||t==71||t==73||t==75;}
    long regenAt=0;
    Map<Block,Integer> villageOriginal=new HashMap<>();
    void throwItem(){int t=active();if(t==EMPTY||!owned(t))return;drops.add(new Drop(t,x+Math.sin(yaw)*.9,y+eye()*.65,z+Math.cos(yaw)*.9,.09,-100));if(!creative)consume(t);slots[selected]=EMPTY;swing=1;}
    void prepareRegeneration(){Map<Block,Integer> old=new HashMap<>(blocks);Set<Block> doors=new HashSet<>(openDoors);double a=x,b=y,c=z,yy=yaw,pp=pitch,fp=fallPeak;generateVillage();villageOriginal.clear();villageOriginal.putAll(blocks);blocks.clear();blocks.putAll(old);openDoors.clear();openDoors.addAll(doors);x=a;y=b;z=c;yaw=yy;pitch=pp;fallPeak=fp;regenAt=System.nanoTime()+60_000_000_000L;}
    void renewVillage(){if(!village||!regenerate||System.nanoTime()<regenAt)return;regenAt=System.nanoTime()+60_000_000_000L;int count=0;for(var e:villageOriginal.entrySet()){Block b=e.getKey();if(blocks.containsKey(b))continue;if(Math.abs(x-b.x()-.5)<.8&&Math.abs(z-b.z()-.5)<.8&&b.y()<y+body()&&b.y()+1>y)continue;if(mobInBlock(b))continue;blocks.put(b,e.getValue());count++;}if(count>0)chat("[Köy] "+count+" blok yeniden oluştu.");}

    boolean classAllowed(int t){return switch(t){case UZI->false;case SABER,SWORD->skinId==0;case 70->skinId==1;case ROSE->skinId==2;case BAZOOKA,WHIP->skinId==3;default->true;};}
    boolean owned(int t){return classAllowed(t)&&!removed(t)&&(creative||t==64||stock[t]>0);}
    void consume(int t){if(!creative&&t!=64&&--stock[t]<=0){stock[t]=0;for(int i=0;i<8;i++)if(slots[i]==t)slots[i]=64;}}
    void drop(Block b,Integer t){if(t!=null&&t!=57&&!creative)drops.add(new Drop(t,b.x()+.5,b.y()+.45,b.z()+.5, .045,0));}
    void survivalStart(){Arrays.fill(slots,64);Arrays.fill(stock,0);}
    boolean hardBlock(Integer t){return t!=null&&(t==18||t==19||t==25||t==35||t==36||t==37||t==41);}
    void minePick(){if(cooldown>0)return;if(aimMob(3)){hitMob(scaled(12));sound(1);cooldown=12;return;}Hit h=ray();if(h!=null){Block b=h.block();if(marketProtected(b)){chat("[Pazar] Tüccar alanı korumalı.");cooldown=12;return;}Integer t=blocks.remove(b);drop(b,t);openDoors.remove(b);sound(1);cooldown=8;}}
    // Deterministic placement keeps LAN worlds identical.
    void placeLootChests(){
        Random r=new Random(73193);int size=practice?42:villageSize, goal=practice?8:90,count=0;
        for(int[] h:houseOrigins){int a=h[0],c=h[1];
            if(!Objects.equals(blocks.get(new Block(a+3,1,c)),5))continue;
            for(int[] off:new int[][]{{1,4},{4,4},{1,2},{4,2}}){
                Block b=new Block(a+off[0],1,c+off[1]);
                if(marketProtected(b)||blocks.containsKey(b)||blocks.containsKey(new Block(b.x(),2,b.z()))||!blocks.containsKey(new Block(b.x(),0,b.z())))continue;
                put(b.x(),1,b.z(),57);count++;break;
            }
        }
        for(int i=0;i<goal*100&&count<goal;i++){
            int a=2+r.nextInt(size-4),c=2+r.nextInt(size-4);
            Block b=new Block(a,1,c);
            if((practice&&a<=8&&c>=17&&c<=25)||mobOccupied(a+.5,1,c+.5)||marketProtected(b)||blocks.containsKey(b)||!blocks.containsKey(new Block(a,0,c))||blocks.containsKey(new Block(a,2,c)))continue;
            put(a,1,c,57);count++;
        }
        if(!practice)for(int[] q:new int[][]{{150,120},{150,180},{100,150},{200,150},{228,120},{110,232},{190,232}}){Block b=new Block(q[0],-3,q[1]);if(!marketProtected(b)&&!blocks.containsKey(b)&&blocks.containsKey(new Block(q[0],-4,q[1])))put(q[0],-3,q[1],57);}
    }
    void renewLoot(){} // Potions only come from broken chests.
    void loot(){drops.clear();}
    void chestLoot(Block b){int roll=mobRandom.nextInt(100);int t=roll<30?66:roll<45?67:roll<55?68:-1;if(t>=0){drops.add(new Drop(t,b.x()+.5,b.y()+.45,b.z()+.5,.08,0));chat("[Sandık] "+names[t]);}else chat("[Sandık] Boş çıktı.");}
    void updateDrops(){for(int i=drops.size()-1;i>=0;i--){Drop d=drops.get(i);double yy=d.y(),v=d.vy()-.012;double next=yy+v;Block b=new Block((int)Math.floor(d.x()),(int)Math.floor(next-.18),(int)Math.floor(d.z()));if(inside(b,d.x(),next-.18,d.z())){next=b.y()+1.2;v=0;}if(next< -16){drops.remove(i);continue;}if(d.age()>20&&Math.hypot(x-d.x(),z-d.z())<1.05&&Math.abs(y+.6-next)<1.35){
            int type=d.type();if(!classAllowed(type))continue;
            if(type==UZI){stock[UZI]++;stock[ROCKET]+=5;}else if(type==BAZOOKA){stock[BAZOOKA]++;stock[ROCKET]+=5;chat("[Eşya] Bazuka alındı. +5 roket.");}
            else if(type==ROCKET){stock[ROCKET]++;chat("[Eşya] 1 roket alındı.");}
            else {stock[type]++;if(type==70&&stock[type]==1)iceCharges=3;}
            boolean addToBar=type!=ROCKET;
            if(addToBar){boolean found=false;for(int t:slots)if(t==type)found=true;if(!found)for(int k=0;k<8;k++)if(k!=1&&slots[k]==64){slots[k]=type;break;}}
            drops.remove(i);sound(0);continue;}drops.set(i,new Drop(d.type(),d.x(),next,d.z(),v,d.age()+1));}}
    boolean dropVisible(Drop d){double dx=d.x()-x,dy=d.y()-(y+eye()),dz=d.z()-z,len=Math.sqrt(dx*dx+dy*dy+dz*dz);if(len>18)return false;for(double t=.12;t<len-.2;t+=.12){double a=x+dx*t/len,b=y+eye()+dy*t/len,c=z+dz*t/len;if(inside(new Block((int)Math.floor(a),(int)Math.floor(b),(int)Math.floor(c)),a,b,c))return false;}return true;}
    void drawDrops(Graphics2D g,int w,int h){for(Drop d:drops){if(!dropVisible(d))continue;Vec v=camera(d.x(),d.y()+Math.sin(d.age()*.08)*.04,d.z());if(v.z()<.15)continue;int a=(int)(w/2+w*.68*v.x()/v.z()),b=(int)(h/2-w*.68*v.y()/v.z());int n=(int)Math.max(5,Math.min(85,w*.22/v.z()));if(a> -n&&a<w+n&&b> -n&&b<h+n)item(g,a,b,n,d.type());}}
    void leaveIce(){int ax=(int)Math.floor(x),az=(int)Math.floor(z),ay=(int)Math.floor(y)-1;for(int i=-5;i<=5;i++)for(int j=-5;j<=5;j++){if(i*i+j*j>25)continue;Block b=new Block(ax+i,ay,az+j);Integer t=blocks.get(b);if(t!=null&&(t==0||t==21||t==20||t==18||t==19)&&!blocks.containsKey(new Block(b.x(),b.y()+1,b.z())))blocks.put(b,32);}}
    boolean wheelChest(Block b){return village&&Objects.equals(blocks.get(b),57)&&Objects.equals(blocks.get(new Block(b.x(),b.y()-1,b.z())),55);}
    void spinChest(){if(!creative&&stock[37]<=0){chat("[Çark] Bir elmas gerekli.");return;}if(!creative)consume(37);int[] pool={BAZOOKA,SABER,70,UZI};int a=mobRandom.nextInt(pool.length),b=(a+1+mobRandom.nextInt(pool.length-1))%pool.length;for(int t:new int[]{pool[a],pool[b]}){stock[t]++;if(t==BAZOOKA||t==UZI)stock[ROCKET]+=5;if(t==70)iceCharges=3;boolean found=false;for(int v:slots)if(v==t)found=true;if(!found)for(int i=0;i<8;i++)if(slots[i]==EMPTY){slots[i]=t;break;}}chat("[Çark] "+names[pool[a]]+" + "+names[pool[b]]+" kazandın!");sound(5);}
    void wheel(int a,int c){put(a,0,c,55);put(a,1,c,57);for(int i=-2;i<=2;i++)for(int h=2;h<=6;h++)if(i*i+(h-4)*(h-4)>=3&&i*i+(h-4)*(h-4)<=6)put(a+i,h,c+2,(i+h)%2==0?36:9);put(a,4,c+2,43);put(a,1,c+2,41);}
    void extra(boolean right){if(!right||cooldown>0)return;int t=active();Hit hit=ray();switch(t){
      case 66 -> {health=Math.min(maxHealth(),health+30);consume(t);}
      case 67 -> {vy=.36;grounded=false;consume(t);}
      case 68 -> {if(hit!=null){Block b=hit.previous();if(b!=null&&!collides(b.x()+.5,b.y(),b.z()+.5)){x=b.x()+.5;y=b.y();z=b.z()+.5;vy=0;consume(t);}}}
      case 70 -> {if(!creative&&iceCharges<=0){int n=Math.min(3,stock[ROCKET]);if(n==0){chat("[Buz] Mühimmat yok!");return;}iceCharges=n;stock[ROCKET]-=n;}if(!creative)iceCharges--;int frozen=0;for(Mob m:mobs)if(m.hp>0&&Math.sqrt(Math.pow(m.x-x,2)+Math.pow(m.y-y,2)+Math.pow(m.z-z,2))<=5){m.frozen=188;frozen++;}leaveIce();if(frozen>=3){achieveText="Macera Zamanı · 3 kişiyi aynı anda dondurdun!";achieveTicks=240;unlock("Macera Zamanı — 3 kişiyi aynı anda dondur.");chat("[Başarım] "+playerName+" — Macera Zamanı!");}else chat("[Buz] "+frozen+" canlı donduruldu.");}
      case 72 -> {minePick();}
      case 74 -> {if(aimMob(5)){targetMob.hp=Math.min(50,targetMob.hp+6);lastMob=targetMob;showMob=150;}}
    }sound(5);cooldown=18;}

    double swing=0,walkPhase=0,stepDistance=0;
    boolean inventory=false, paused=false, settings=false;
    final int BAZOOKA=60, SABER=61, VORTEX=62, WAND=63, EMPTY=64, EGG=65, ROCKET=76;
    final Random mobRandom=new Random();
    static final int NPC_MAX_HP=50;
    static class Mob { double x,y,z,angle,phase,vy,peak; boolean training; int hp=NPC_MAX_HP,flee,idle,hurt,model,frozen; Mob(double x,double y,double z,int model){this.x=x;this.y=y;this.z=z;this.model=model;peak=y;} }
    final java.util.List<Mob> mobs=new ArrayList<>();
    Mob targetMob,lastMob; int showMob; int trainingRespawn,trainingCycle; boolean trainingRising;
    static final double TRAIN_X=3.5,TRAIN_Z=21.5;
    void spawnTraining(){Mob m=new Mob(TRAIN_X,1,TRAIN_Z,4);m.training=true;m.angle=Math.PI/2;mobs.add(m);trainingCycle=0;trainingRising=false;}
    void trainingTick(){if(!practice)return;Mob t=null;for(Mob m:mobs)if(m.training){t=m;break;}if(t==null||t.hp<=0){if(++trainingRespawn>=125){mobs.removeIf(m->m.training);spawnTraining();trainingRespawn=0;}return;}trainingRespawn=0;t.x=TRAIN_X;t.y=1;t.z=TRAIN_Z;t.vy=0;t.phase=0;if(++trainingCycle>=31){trainingCycle=0;if(t.hp<=5)trainingRising=true;if(t.hp>=50)trainingRising=false;t.hp=Math.max(5,Math.min(50,t.hp+(trainingRising?5:-5)));}}
    void trainingLabel(Graphics2D g,int w,int h){if(!practice)return;for(Mob m:mobs)if(m.training&&m.hp>0&&Math.hypot(x-m.x,z-m.z)<14){Vec v=camera(m.x,m.y+2.1,m.z);if(v.z()>.2){int a=(int)(w/2+w*.68*v.x()/v.z()),b=(int)(h/2-w*.68*v.y()/v.z());g.setColor(new Color(18,15,24,220));g.fillRect(a-60,b-20,120,24);g.setColor(new Color(90,210,110));g.fillRect(a-55,b-3,110*m.hp/50,4);g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,12));g.drawString("TEST  "+m.hp+" / 50",a-42,b-6);}}}

    void lootLabels(Graphics2D g,int w,int h){
        for(Block b:blocks.nearby(x,z,12)){if(!Objects.equals(blocks.get(b),57)||marketProtected(b))continue;
            double a=b.x()+.5,c=b.z()+.5,yy=b.y()+.95;
            double dx=a-x,dy=yy-y-eye(),dz=c-z,len=Math.sqrt(dx*dx+dy*dy+dz*dz);
            if(len>12||len<.1)continue;boolean visible=true;
            for(double t=.15;t<len-.15;t+=.12){double xx=x+dx*t/len,zz=z+dz*t/len,yyy=y+eye()+dy*t/len;if(inside(new Block((int)Math.floor(xx),(int)Math.floor(yyy),(int)Math.floor(zz)),xx,yyy,zz)){visible=false;break;}}
            if(!visible)continue;Vec v=camera(a,yy,c);if(v.z()<.2)continue;
            int px=(int)(w/2+w*.68*v.x()/v.z()),py=(int)(h/2-w*.68*v.y()/v.z());
            g.setFont(new Font("SansSerif",Font.BOLD,Math.max(15,h/55)));String label="GANİMET SANDIĞI";int tw=g.getFontMetrics().stringWidth(label);
            g.setColor(new Color(20,13,8,210));g.fillRoundRect(px-tw/2-5,py-20,tw+10,24,6,6);g.setColor(new Color(255,211,100));g.drawString(label,px-tw/2,py);
        }
    }
    void resetMob(){mobs.clear();targetMob=lastMob=null;showMob=0;}
    boolean mobSolid(double a,double b,double c){for(int i=(int)Math.floor(a-.24);i<=(int)Math.floor(a+.24);i++)for(int j=(int)Math.floor(b+1e-7);j<=(int)Math.floor(b+1.82-1e-7);j++)for(int k=(int)Math.floor(c-.24);k<=(int)Math.floor(c+.24);k++)for(Shape q:shapes(new Block(i,j,k)))if(a+.24>i+q.x()+1e-7&&a-.24<i+q.x()+q.w()-1e-7&&b+1.82>j+q.y()+1e-7&&b<j+q.y()+q.h()-1e-7&&c+.24>k+q.z()+1e-7&&c-.24<k+q.z()+q.d()-1e-7)return true;return false;}
    boolean mobSafe(double a,double b,double c){return !mobSolid(a,b,c)&&mobSolid(a,b-.07,c);}
    boolean mobOccupied(double a,double b,double c){for(Mob m:mobs)if(m.hp>0&&Math.hypot(a-m.x,c-m.z)<.55&&Math.abs(b-m.y)<1.82)return true;return false;}
    boolean mobInBlock(Block b){for(Mob m:mobs)if(m.hp>0&&Math.abs(m.x-b.x()-.5)<.8&&Math.abs(m.z-b.z()-.5)<.8&&b.y()<m.y+1.82&&b.y()+1>m.y)return true;return false;}
    void updateMob(){trainingTick();showMob=Math.max(0,showMob-1);for(Mob m:mobs){if(m.hp<=0)continue;m.hurt=Math.max(0,m.hurt-1);if(m.training){if(m.frozen>0)m.frozen--;continue;}boolean ground=mobSolid(m.x,m.y-.06,m.z);if(ground&&m.vy<=0){m.peak=m.y;m.vy=0;if(m.frozen>0){m.frozen--;continue;}if(m.flee>0){m.flee--;m.angle=Math.atan2(m.x-x,m.z-z);if(m.flee==0)m.idle=100;}else if(m.idle>0)m.idle--;else if(mobRandom.nextInt(180)==0){m.idle=80;m.angle=mobRandom.nextDouble()*Math.PI*2;}if(m.idle==0){double speed=m.flee>0?.075:.025,a=m.x+Math.sin(m.angle)*speed,c=m.z+Math.cos(m.angle)*speed;if(mobSafe(a,m.y,c)&&Math.hypot(a-x,c-z)>.65){m.x=a;m.z=c;m.phase+=speed*12;}else m.angle+=Math.PI*.6;}}else{m.vy=Math.max(-.45,m.vy-.0105);int steps=Math.max(1,(int)Math.ceil(Math.abs(m.vy)/.02));double step=m.vy/steps;for(int i=0;i<steps;i++){if(mobSolid(m.x,m.y+step,m.z)){if(step<0){int dmg=(int)Math.ceil(m.peak-m.y-3.05);if(dmg>0)hitMob(m,dmg);}m.vy=0;m.peak=m.y;break;}m.y+=step;}if(m.y< -15){m.hp=0;chat("[Dünya] Bir insan boşluğa düştü.");}}if(mobRandom.nextInt(1300)==0)sound(6);}mobs.removeIf(m->m.hp<=0);}
    void hitMob(Mob m,int amount){if(m==null||m.hp<=0)return;sound(6);m.hp=Math.max(0,m.hp-amount);if(m.hp==0&&!m.training)reward();m.hurt=12;m.flee=65;m.idle=0;lastMob=m;showMob=240;}
    void hitMob(int amount){hitMob(targetMob,amount);}
    Mob mobAt(double a,double b,double c){for(Mob m:mobs)if(m.hp>0&&Math.abs(a-m.x)<.32&&Math.abs(c-m.z)<.32&&b>=m.y&&b<=m.y+1.82)return m;return null;}
    boolean aimMob(double range){targetMob=null;for(double t=.05;t<=range;t+=.04){double a=x+Math.sin(yaw)*Math.cos(pitch)*t,b=y+eye()-Math.sin(pitch)*t,c=z+Math.cos(yaw)*Math.cos(pitch)*t;Block q=new Block((int)Math.floor(a),(int)Math.floor(b),(int)Math.floor(c));if(inside(q,a,b,c))return false;targetMob=mobAt(a,b,c);if(targetMob!=null)return true;}return false;}
    void mobBox(Mob m,java.util.List<Face> faces,double a,double b,double c,double ww,double hh,double dd,Color col){for(int i=0;i<6;i++){int[] d=dirs[i];Vec[] v=new Vec[4];double depth=0;for(int j=0;j<4;j++){int[] k=corners[i][j];double u=a+k[0]*ww,l=c+k[2]*dd;double xx=m.x+u*Math.cos(m.angle)+l*Math.sin(m.angle),zz=m.z-u*Math.sin(m.angle)+l*Math.cos(m.angle);v[j]=camera(xx,m.y+b+k[1]*hh,zz);depth+=v[j].z();}faces.add(new Face(v,shade(m.frozen>0?new Color(115,200,255):m.hurt>0?new Color(235,85,75):col,lighting[i]),depth/4));}}
    void mobFaces(java.util.List<Face> faces){for(Mob m:mobs)mobFaces(m,faces);}
    void mobFaces(Mob m,java.util.List<Face> faces){
        if(m.hp<=0)return;
        Color skin=new Color(205,157,120), coat=new Color(135,49,42), jeans=new Color(48,52,58), hair=new Color(38,30,25), shoes=new Color(225,220,208), tee=new Color(225,222,210);
        Color[] coats={coat,new Color(50,65,58),new Color(220,165,45),new Color(75,68,130),new Color(95,225,155),new Color(50,50,55)};coat=coats[m.model%6];hair=new Color[]{hair,new Color(112,70,40),new Color(210,170,85),new Color(65,42,25),new Color(95,95,95),new Color(24,24,24)}[m.model%6];if(m.model%2==1)jeans=new Color(105,94,77);if(m.model==4)skin=new Color(150,100,73);double stride=Math.sin(m.phase)*.12;
        for(int i=0;i<2;i++){double a=i==0?-.17:.015,z=i==0?stride:-stride;
            mobBox(m,faces,a,.02,-.13+z,.155,.12,.28,shoes);
            mobBox(m,faces,a,.14,-.105+z,.155,.68,.21,jeans);
            double arm=i==0?-.29:.17;
            mobBox(m,faces,arm,.88,-.09-z,.12,.52,.18,coat);
            mobBox(m,faces,arm,.76,-.09-z,.12,.12,.18,skin);
        }
        mobBox(m,faces,-.17,.82,-.13,.34,.57,.26,coat);
        mobBox(m,faces,-.045,.87,.131,.09,.48,.015,tee);
        mobBox(m,faces,-.065,1.39,-.065,.13,.10,.13,skin);
        mobBox(m,faces,-.15,1.48,-.145,.30,.30,.29,skin);
        mobBox(m,faces,-.155,1.72,-.15,.31,.08,.30,hair);
        mobBox(m,faces,-.155,1.57,-.15,.31,.16,.06,hair);
        mobBox(m,faces,-.155,1.65,.11,.10,.08,.045,hair);
        for(double a:new double[]{-.10,.035}){mobBox(m,faces,a,1.61,.146,.065,.026,.01,tee);mobBox(m,faces,a+.022,1.61,.157,.024,.026,.008,hair);}
        mobBox(m,faces,-.042,1.53,.146,.084,.014,.01,new Color(123,75,62));
    }
    void mobHUD(Graphics2D g){Mob m=aimMob(5)?targetMob:showMob>0?lastMob:null;if(m==null)return;int a=18,b=270;g.setColor(new Color(0,0,0,170));g.fillRoundRect(a,b,220,54,8,8);g.setColor(Color.WHITE);g.drawString((m.training?"Test hedefi | ":"İnsan | ")+m.hp+" / 50",a+10,b+19);g.setColor(new Color(65,35,35));g.fillRect(a+10,b+29,200,12);g.setColor(new Color(76,205,75));g.fillRect(a+10,b+29,m.hp*4,12);}
    double knockX,knockZ;
    void useSpecial(boolean right){
        if(cooldown>0)return;
        Hit hit=ray();
        if(active()==SABER){sound(5);if(hit==null){cooldown=8;return;}Block b=hit.block();if(marketProtected(b)){cooldown=8;return;}drop(b,blocks.remove(b));openDoors.remove(b);destroyed++;cooldown=8;}
        if(active()==VORTEX){if(hit==null)return;Block b=hit.block();java.util.List<Block> near=new ArrayList<>(blocks.keySet());near.removeIf(q->marketProtected(q)||Math.abs(q.x()-b.x())+Math.abs(q.y()-b.y())+Math.abs(q.z()-b.z())>2);near.sort(Comparator.comparingInt(q->Math.abs(q.x()-b.x())+Math.abs(q.y()-b.y())+Math.abs(q.z()-b.z())));for(int i=0;i<Math.min(9,near.size());i++){blocks.remove(near.get(i));openDoors.remove(near.get(i));destroyed++;}blasts.add(new Blast(b.x()+.5,b.y()+.5,b.z()+.5,28));sound(4);cooldown=35;}
        if(active()==WAND){if(hit==null||hit.previous()==null)return;Block b=hit.previous();for(int i=0;i<5;i++){Block q=new Block(b.x(),b.y()+i,b.z());if(blocks.containsKey(q)||marketProtected(q))break;blocks.put(q,9);if(collides(x,y,z)){blocks.remove(q);break;}}placeSound();cooldown=18;}
    }
    record Rocket(double x,double y,double z,double dx,double dy,double dz,int life) {}
    record Blast(double x,double y,double z,int life) {}
    java.util.List<Rocket> rockets=new ArrayList<>();
    java.util.List<Blast> blasts=new ArrayList<>();
    int cooldown=0, shots=0, destroyed=0;
    void fire(){
        if(cooldown>0)return;
        if(!creative&&rocketAmmo<=0){if(skinId==3){slots[selected]=WHIP;}return;}
        double dx=Math.sin(yaw)*Math.cos(pitch),dy=-Math.sin(pitch),dz=Math.cos(yaw)*Math.cos(pitch);
        rockets.add(new Rocket(x+dx*.35,y+eye()+dy*.35,z+dz*.35,dx,dy,dz,100));
        if(!creative){rocketAmmo--;if(rocketAmmo==0&&skinId==3)slots[selected]=WHIP;}
        if(net!=null)net.attack(this,20,scaled(40));
        cooldown=65;shots++;sound(3);
    }
    void explode(Block target){
        java.util.List<Block> near=new ArrayList<>();
        for(Block b:blocks.nearby(target.x(),target.z(),2))if(!marketProtected(b)&&Math.abs(b.x()-target.x())+Math.abs(b.y()-target.y())+Math.abs(b.z()-target.z())<=2)near.add(b);
        near.sort(Comparator.comparingInt((Block b)->Math.abs(b.x()-target.x())+Math.abs(b.y()-target.y())+Math.abs(b.z()-target.z())).thenComparingInt(Block::x).thenComparingInt(Block::y).thenComparingInt(Block::z));
        for(int i=0;i<Math.min(4,near.size());i++){Block b=near.get(i);blocks.remove(b);openDoors.remove(b);destroyed++;}
        blasts.add(new Blast(target.x()+.5,target.y()+.5,target.z()+.5,28));sound(4);for(Mob m:mobs){double md=Math.sqrt(Math.pow(m.x-target.x()-.5,2)+Math.pow(m.y+.8-target.y()-.5,2)+Math.pow(m.z-target.z()-.5,2));if(md<4)hitMob(m,(int)Math.ceil(12*(1-md/4)));}
        double distance=Math.sqrt(Math.pow(x-target.x()-.5,2)+Math.pow(y+body()/2-target.y()-.5,2)+Math.pow(z-target.z()-.5,2));
        if(distance<4){damage((int)Math.ceil(10*(1-distance/4)),"Patlama sonucu öldün.");if(!dead&&!flying){vy=Math.max(vy,.258);grounded=false;double dx=x-target.x()-.5,dz=z-target.z()-.5,n=Math.hypot(dx,dz);if(n>.1){knockX=dx/n*.12;knockZ=dz/n*.12;}}}
    }
    void updateRockets(){
        cooldown=Math.max(0,cooldown-1);
        java.util.List<Rocket> next=new ArrayList<>();
        for(Rocket r:rockets){boolean hit=false;double a=r.x(),b=r.y(),c=r.z();for(int i=0;i<8;i++){a+=r.dx()*.095;b+=r.dy()*.095;c+=r.dz()*.095;Block q=new Block((int)Math.floor(a),(int)Math.floor(b),(int)Math.floor(c));Mob m=mobAt(a,b,c);if(m!=null){hitMob(m,scaled(40));explode(q);hit=true;break;}if(inside(q,a,b,c)){explode(q);hit=true;break;}}if(!hit&&r.life()>1)next.add(new Rocket(a,b,c,r.dx(),r.dy(),r.dz(),r.life()-1));}
        rockets=next;blasts.replaceAll(b->new Blast(b.x(),b.y(),b.z(),b.life()-1));blasts.removeIf(b->b.life()<=0);
    }
    void setPause(boolean value){paused=value;settings=false;keys.clear();if(value)releaseMouse();else captureMouse();}
    void respawn(){
        dead=false;paused=false;settings=false;inventory=false;vy=0;crouching=false;keys.clear();rockets.clear();blasts.clear();cooldown=0;
        Block best=null;double score=Double.MAX_VALUE;
        for(Block b:blocks.keySet()){double a=b.x()+.5,c=b.z()+.5,yy=b.y()+1; if(collides(a,yy,c)||!collides(a,yy-.08,c))continue;double d=Math.hypot(a-(village?17.5:7.5),c-(village?17.5:7.5))+Math.abs(yy-1)*.15;if(d<score){score=d;best=b;}}
        if(best==null){blocks.put(new Block(7,0,7),0);x=7.5;y=1;z=7.5;}else{x=best.x()+.5;y=best.y()+1;z=best.z()+.5;}
        grounded=true;yaw=0;pitch=.25;resetVitals();randomVillageSpawn();if(skinId==3&&rocketAmmo==0){rocketAmmo=5;slots[0]=BAZOOKA;}captureMouse();
    }
    Rectangle menuButton(int i){return new Rectangle(getWidth()/2-190,getHeight()/2-5+i*57,380,50);}
    void menuClick(Point p){
        if(dead){if(menuButton(0).contains(p))respawn();else if(menuButton(1).contains(p)){returnHome();}return;}
        if(settings){if(menuButton(0).contains(p))sensitivity=Math.max(.001,sensitivity-.0005);else if(menuButton(1).contains(p))sensitivity=Math.min(.012,sensitivity+.0005);else if(menuButton(2).contains(p))changeMode();else if(menuButton(3).contains(p))controls(frame);return;}
        if(menuButton(0).contains(p))setPause(false);else if(menuButton(1).contains(p))settings=true;else if(menuButton(2).contains(p)){returnHome();}else if(menuButton(3).contains(p)){if(saveWorld())System.exit(0);}
    }
    void centered(Graphics2D g,String text,int y,int size,Color color){g.setFont(new Font("SansSerif",Font.BOLD,size));g.setColor(color);g.drawString(text,(getWidth()-g.getFontMetrics().stringWidth(text))/2,y);}
    void drawButton(Graphics2D g,int i,String text){Rectangle r=menuButton(i);boolean hover=r.contains(pointer);g.setColor(hover?new Color(68,111,83):new Color(50,59,65));g.fillRoundRect(r.x,r.y,r.width,r.height,8,8);g.setColor(hover?new Color(166,240,156):new Color(123,139,147));g.drawRoundRect(r.x,r.y,r.width,r.height,8,8);centered(g,text,r.y+32,19,Color.WHITE);}
    void overlay(Graphics2D g,int w,int h){
        g.setPaint(new GradientPaint(0,0,dead?new Color(83,9,17,225):new Color(13,23,30,225),0,h,new Color(10,15,22,245)));g.fillRect(0,0,w,h);
        int cy=h/2;
        centered(g,"S K Y h i c   /   1 3",cy-132,13,new Color(169,197,180));
        centered(g,dead?"ÖLDÜN!":settings?"AYARLAR":"OYUN DURAKLATILDI",cy-78,dead?53:34,dead?new Color(255,119,110):Color.WHITE);
        if(dead){centered(g,deathReason,cy-42,19,Color.WHITE);centered(g,"Ölümler: "+deaths+"    |    Patlatılan blok: "+destroyed,cy-14,14,new Color(220,190,190));drawButton(g,0,"Yeniden doğ");drawButton(g,1,"Sunucudan çık");centered(g,"R ile yeniden doğ",cy+133,13,new Color(210,190,190));}
        else if(settings){centered(g,"Fare hassasiyeti: "+Math.round(sensitivity*10000),cy-25,18,Color.WHITE);drawButton(g,0,"Hassasiyeti azalt");drawButton(g,1,"Hassasiyeti artır");drawButton(g,2,"Mod: "+(creative?"Yaratıcı":"Hayatta kalma"));drawButton(g,3,"Çözünürlük ve tuşlar");}
        else{centered(g,"Dünya duraklatıldı",cy-32,16,new Color(195,213,203));drawButton(g,0,"Oyuna dön");drawButton(g,1,"Ayarlar");drawButton(g,2,"Sunucudan çık");drawButton(g,3,"Oyundan çık");}
    }
    void effects(Graphics2D g,int w,int h){double f=w*.68;for(Rocket r:rockets){Vec v=camera(r.x(),r.y(),r.z());if(v.z()>.1){int a=(int)(w/2+f*v.x()/v.z()),b=(int)(h/2-f*v.y()/v.z()),sz=(int)Math.min(50,Math.max(4,25/v.z()));g.setColor(new Color(255,160,42,160));g.fillOval(a-sz,b-sz,sz*2,sz*2);g.setColor(Color.WHITE);g.fillOval(a-sz/2,b-sz/2,sz,sz);}}for(Blast e:blasts){Vec v=camera(e.x(),e.y(),e.z());if(v.z()>.1){int a=(int)(w/2+f*v.x()/v.z()),b=(int)(h/2-f*v.y()/v.z()),sz=(int)Math.min(300,(29-e.life())*25/v.z());g.setColor(new Color(255,160,35,Math.min(255,e.life()*8)));g.fillOval(a-sz,b-sz,sz*2,sz*2);g.setColor(new Color(255,238,150,Math.min(255,e.life()*8)));g.fillOval(a-sz/2,b-sz/2,sz,sz);}}}

    int drag=-1,dragSlot=-1; Point pointer=new Point();
    double sensitivity=.0035;
    Robot robot; boolean captured=false; Cursor blank;
    final Color[] palette={new Color(0x4d6a41),new Color(0xef3737),new Color(0x3282fa),new Color(0xffdc2d),new Color(0x5a4634),new Color(0xaa703a),new Color(0x9db7c9),new Color(0xc29152),new Color(0xff8b23),new Color(0xa34be9),new Color(0xf569b9),new Color(0xeeeeee),new Color(0x262630),new Color(0x777777),new Color(0x70c6ff),new Color(0x21b9b5),new Color(0xa6ed32),new Color(0x704b37),new Color(0x70737a),new Color(0x585a60),new Color(0x5a4639),new Color(0x445f3a),new Color(0xe5d49a),new Color(0xd1bc85),new Color(0x6d3b35),new Color(0x6f7378),new Color(0x715940),new Color(0x88735d),new Color(0x4e3a2b),new Color(0xd5d3bb),new Color(0x563e29),new Color(0x223f26),new Color(0x7aa7bf),new Color(0xf8fcff),new Color(0x2b2b31),new Color(0xc6c9cc),new Color(0xf5c52c),new Color(0x42e5d6),new Color(0x2cc96b),new Color(0xb52028),new Color(0x244eb5),new Color(0x241d2d),new Color(0x783b40),new Color(0xe8b657),new Color(0xe6ddd5),new Color(0x4d9c91),new Color(0xb6eee0),new Color(0xe38a18),new Color(0x72952a),new Color(0xd6bd3f),new Color(0x427c34),new Color(0xa0a7b6),new Color(0xad674e),new Color(0xc57b57),new Color(0x57aa92),new Color(0x9461c8),new Color(0x8e6338),new Color(0xb17b32),new Color(0x64666a),new Color(0x986b3e),new Color(0x536b48),new Color(0x36eaff),new Color(0xa65bff),new Color(0xf4be52),new Color(0x9b7d5f),new Color(0xe2b38c),Color.PINK,Color.CYAN,Color.MAGENTA,Color.ORANGE,new Color(0xaaddff),Color.YELLOW,Color.GRAY,Color.GREEN,Color.RED,Color.WHITE,new Color(0xcc5a2f),new Color(0x333b43),new Color(0xc4c7d0),new Color(0x922a54),new Color(0x73503b)};
    final String[] names={"Yesil","Kirmizi","Mavi","Sari","Odun","Kapi","Cam","Merdiven","Turuncu","Mor","Pembe","Beyaz","Siyah","Gri","Acik mavi","Turkuaz","Lime","Kahverengi","Tas","Kiriktas","Toprak","Cimen","Kum","Kum tasi","Tugla","Tas tugla","Mes e tahtasi","Hus tahtasi","Ladin tahtasi","Hus odunu","Ladin odunu","Yaprak","Buz","Kar","Komur","Demir","Altin","Elmas","Zumrut","Kiziltas","Lapis","Obsidyen","Nether tasi","Parlayan tas","Kuvars","Prizmarin","Deniz feneri","Balkabagi","Karpuz","Sunger","Kaktus","Kil","Terrakota","Bakir","Oksitli bakir","Ametist","Kitaplik","Sandik","Firin","Calisma masasi","Bazuka","Işın kılıcı","Kaos küresi","İnşa asası","Bos el","İnsan çağırma yumurtası","Şifa iksiri","Sıçrama iksiri","Işınlanma iksiri","Patlama küresi","Buz asası","Şok çubuğu","Kazma","Rüzgar botu","Canlandırma iksiri","Işık feneri","Ortak mühimmat","Uzi","Şövalye kılıcı","Can emen gül","Kırbaç"};
    Set<Integer> keys = new HashSet<>();
    double x,y,z,yaw,pitch,vy;
    boolean dead, grounded;
    Point mouse;
    int deaths;
    final double radius=.28, height=1.75;
    javax.swing.Timer gameTimer;
    SkyBlock() {
        setPreferredSize(new Dimension(960,640));
        setFocusable(true);setFocusTraversalKeysEnabled(false);
        reset();
        try{robot=new Robot();blank=Toolkit.getDefaultToolkit().createCustomCursor(new java.awt.image.BufferedImage(16,16,2),new Point(),"hidden");}catch(Exception ignored){}
        addKeyListener(new KeyAdapter(){
            public void keyPressed(KeyEvent e){
                int k=mapped(e.getKeyCode()); boolean first=keys.add(k);
                if(chatOpen){keys.clear();if(k==KeyEvent.VK_ENTER){if(!chatText.isBlank()){chat("<"+playerName+"> "+chatText);if(net!=null)net.chat(chatText);}closeChat();}else if(k==KeyEvent.VK_ESCAPE)closeChat();else if(k==KeyEvent.VK_BACK_SPACE&&!chatText.isEmpty())chatText=chatText.substring(0,chatText.length()-1);return;}
                if((k==KeyEvent.VK_T||k==KeyEvent.VK_ALT_GRAPH) && first && !dead && !paused && !inventory){chatOpen=true;chatText="";skipChatChar=true;releaseMouse();keys.clear();leftHeld=false;return;}
                if(intro>0){keys.clear();return;}
                if(k==KeyEvent.VK_E && first && !dead && !paused && intro==0){if(nearMarket()&&!inventory)buyWeapon();else if(creative)toggleInventory();return;}
                if(k==KeyEvent.VK_ESCAPE && first){if(dead)return;if(inventory)toggleInventory();else if(settings)settings=false;else setPause(!paused);keys.add(k);return;}
                if(dead){if(k==KeyEvent.VK_R&&first)respawn();return;}if(paused)return;
                if(k==KeyEvent.VK_F5 && first)sensitivity=Math.max(.001,sensitivity-.0005);
                if(k==KeyEvent.VK_F6 && first)sensitivity=Math.min(.012,sensitivity+.0005);
                if(inventory||intro>0)return;
                if(first&&k==KeyEvent.VK_V){thirdPerson=!thirdPerson;return;}
                if(stunned>0){keys.clear();return;}if(first&&k==KeyEvent.VK_F){ability();return;}
                if(first&&k==KeyEvent.VK_X){chat(creative||ultKills>=5?"[Ulti] Güç henüz tanımlanmadı.":"[Ulti] "+ultKills+" / 5");return;}
                if(k==KeyEvent.VK_TAB){showTab=true;return;}
                if(first&&k==KeyEvent.VK_W){long now=System.nanoTime()/1000000;if(now-lastW<330)sprint=true;lastW=now;}
                if(first&&k==KeyEvent.VK_CONTROL&&sprint&&grounded&&!flying&&slideWait==0){sliding=30;slideWait=55;slideYaw=yaw;sprint=false;}
                if(first&&k==KeyEvent.VK_SHIFT&&!flying&&dashWait==0&&(key(KeyEvent.VK_A)||key(KeyEvent.VK_D))){dashDir=key(KeyEvent.VK_A)?-1:1;dash=10;dashWait=35;}
                if(e.getKeyCode()==KeyEvent.VK_Q&&first){for(int i=0;i<8;i++)if(slots[i]==EMPTY){selected=i;return;}chat("[Envanter] Boş el için bir yuva boşalt.");return;}
                if(k==KeyEvent.VK_SPACE&&first&&creative){long now=System.nanoTime()/1000000;if(lastSpace!=0&&now-lastSpace<=320){flying=!flying;vy=0;fallPeak=y;lastSpace=0;}else lastSpace=now;}
                if(e.getKeyCode()==KeyEvent.VK_R&&creative) respawn();
                if(e.getKeyCode()>=KeyEvent.VK_1 && e.getKeyCode()<=KeyEvent.VK_8) selected=e.getKeyCode()-KeyEvent.VK_1;
            }
            public void keyTyped(KeyEvent e){if(chatOpen){if(skipChatChar){skipChatChar=false;return;}char c=e.getKeyChar();if(!Character.isISOControl(c)&&chatText.length()<180)chatText+=c;}}
            public void keyReleased(KeyEvent e){int k=mapped(e.getKeyCode());keys.remove(k);if(k==KeyEvent.VK_W)sprint=false;if(k==KeyEvent.VK_TAB)showTab=false;}
        });
        addFocusListener(new FocusAdapter(){public void focusLost(FocusEvent e){keys.clear();leftHeld=false;sprint=false;releaseMouse();}});
        addMouseListener(new MouseAdapter(){
            public void mouseReleased(MouseEvent e){if(SwingUtilities.isLeftMouseButton(e)){leftHeld=false;mining=null;breakTicks=0;}if(inventory && SwingUtilities.isLeftMouseButton(e))finishDrag(e.getPoint());}
            public void mouseEntered(MouseEvent e){mouse=e.getPoint();}
            public void mouseExited(MouseEvent e){mouse=null;}
            public void mousePressed(MouseEvent e){
                requestFocusInWindow();
                pointer=e.getPoint();
                if(chatOpen||intro>0||stunned>0||marketDialog!=null)return;
                if(dead||paused){if(SwingUtilities.isLeftMouseButton(e))menuClick(pointer);return;}
                if(inventory){if(SwingUtilities.isLeftMouseButton(e))beginDrag(pointer);return;}
                if(dead)return;
                if(!captured && robot!=null){captureMouse();return;}
                swing=1;
                if(SwingUtilities.isLeftMouseButton(e))leftHeld=true;
                if(SwingUtilities.isRightMouseButton(e)){Hit chest=ray();if(chest!=null&&wheelChest(chest.block())){buyWeapon();return;}}
                if(!owned(active()))return;
                if(active()==SABER&&upgrade>=1&&SwingUtilities.isRightMouseButton(e)){throwBlade();return;}
                if(active()==SABER&&bladeFlying)return;
                if(active()==SWORD||active()==ROSE||active()==WHIP||active()==70){classAttack();return;}
                if(active()==UZI){if(leftHeld)shootUzi();return;}
                if(net!=null&&leftHeld&&cooldown==0&&(active()==EMPTY||active()==SABER||active()==72)&&net.attack(SkyBlock.this,active()==SABER?5:3,scaled(active()==SABER?26:active()==72?12:8))){cooldown=12;return;}
                if(!owned(active()))return; if(active()==72){if(SwingUtilities.isLeftMouseButton(e)||SwingUtilities.isRightMouseButton(e))minePick();return;} if(active()>=66){extra(SwingUtilities.isRightMouseButton(e));return;}
                if(SwingUtilities.isLeftMouseButton(e)&&active()!=BAZOOKA&&active()!=VORTEX&&active()!=WAND&&aimMob(active()==SABER?5:3)){if(cooldown==0){hitMob(scaled(active()==SABER?26:8));sound(active()==SABER?5:1);cooldown=12;}return;}
                if(active()==BAZOOKA){if(SwingUtilities.isLeftMouseButton(e)||SwingUtilities.isRightMouseButton(e))fire();return;}
                if(active()==EGG){if(SwingUtilities.isRightMouseButton(e)){Hit h=ray();if(h!=null){Block q=h.block();double a=q.x()+.5,b=q.y()+1,c=q.z()+.5;if(mobs.stream().filter(m->m.hp>0).count()>=20){chat("[Dünya] İnsan sınırı: 20.");return;}if(mobSafe(a,b,c)&&!mobOccupied(a,b,c)){Mob m=new Mob(a,b,c,mobRandom.nextInt(6));m.angle=mobRandom.nextDouble()*Math.PI*2;mobs.add(m);consume(EGG);sound(6);lastMob=m;showMob=120;chat("[Dünya] Yeni insan aramıza katıldı.");}else chat("[Dünya] Burada insan için yer yok.");}}return;}
                if(active()>BAZOOKA&&active()!=EMPTY){useSpecial(SwingUtilities.isRightMouseButton(e));return;}
                Hit hit=ray();
                if(hit==null)return;
                if(SwingUtilities.isLeftMouseButton(e)){if(!creative&&hardBlock(blocks.get(hit.block())))chat("[Kazma] Bu blok için kazma gerekli.");return;}
                if(SwingUtilities.isRightMouseButton(e)&&Objects.equals(blocks.get(hit.block()),5)&&!crouching){
                    Block b=hit.block();boolean opening=!openDoors.contains(b);
                    for(int dy=-1;dy<=1;dy++){Block q=new Block(b.x(),b.y()+dy,b.z());if(Objects.equals(blocks.get(q),5)){if(opening)openDoors.add(q);else openDoors.remove(q);}}
                    if(collides(x,y,z)&&!opening)for(int dy=-1;dy<=1;dy++){Block q=new Block(b.x(),b.y()+dy,b.z());if(Objects.equals(blocks.get(q),5))openDoors.add(q);}
                    return;
                }
                if(active()!=EMPTY&&SwingUtilities.isRightMouseButton(e)&&hit.previous()!=null){
                    Block b=hit.previous();
                    if(!blocks.containsKey(b)&&!marketProtected(b)){
                        Block upper=new Block(b.x(),b.y()+1,b.z());
                        if(active()==5&&(blocks.containsKey(upper)||marketProtected(upper)))return;
                        blocks.put(b, active());if(active()==5)blocks.put(upper,5);
                        if(collides(x,y,z)){blocks.remove(b);if(active()==5)blocks.remove(upper);}else {placeSound();consume(active());}
                    }
                }
            }
        });
        addMouseWheelListener(e -> {if(!inventory&&!paused&&!dead)selected=Math.floorMod(selected+e.getWheelRotation(),8);});
        addMouseMotionListener(new MouseMotionAdapter(){
            public void mouseMoved(MouseEvent e){look(e);}
            public void mouseDragged(MouseEvent e){look(e);}
        });
        gameTimer=new javax.swing.Timer(16,e->{long now=System.nanoTime(); if(lastTick==0)lastTick=now-16000000; int n=(int)Math.min(4,(now-lastTick)/16000000); for(int i=0;i<n;i++)tick(); if(n>0)lastTick=now; repaint();});gameTimer.start();
    }
    boolean village=false;
    void put(int a,int b,int c,int type){if(village&&(a<0||c<0||a>=villageSize||c>=villageSize))return;blocks.put(new Block(a,b,c),type);}
    final java.util.List<int[]> houseOrigins=new ArrayList<>();
    void house(int a,int c,int wall){
        houseOrigins.add(new int[]{a,c});
        clearBox(a+1,1,c+1,a+5,3,c+5);
        for(int i=0;i<7;i++)for(int j=0;j<7;j++){
            put(a+i,0,c+j,19);
            for(int h=1;h<=3;h++)if(i==0||i==6||j==0||j==6){
                if(j==0&&i==3&&h<=2){put(a+i,h,c+j,5);continue;}
                put(a+i,h,c+j,(h==2&&(i==2||i==4)&&(j==0||j==6))||(h==2&&(i==0||i==6)&&j==3)?6:25);
            }
            for(int h=4;h<=4+Math.min(i,6-i);h++)if(h==4+Math.min(i,6-i)||j==0||j==6)put(a+i,h,c+j,34);
        }
        put(a+5,1,c+4,59);
    }
    void tree(int a,int c){for(int h=1;h<=4;h++)put(a,h,c,4);for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)for(int h=3;h<=5;h++)if(Math.abs(i)+Math.abs(j)+(h==5?1:0)<=3&&!blocks.containsKey(new Block(a+i,h,c+j)))put(a+i,h,c+j,31);}
    void oddRing(int a,int c){
        for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++){
            int d=Math.abs(i)+Math.abs(j);
            if(d>=4&&d<=5)put(a+i,1,c+j,41);
            else if(d<=1)put(a+i,0,c+j,46);
        }
        put(a,2,c,46);put(a,3,c,43);
    }
    void crystalPit(int a,int c){
        for(int i=-4;i<=4;i++)for(int j=-4;j<=4;j++){
            int m=Math.abs(i)+Math.abs(j);
            if(m<=2)put(a+i,-1,c+j,41);
            else if(m<=4)put(a+i,0,c+j,42);
        }
        put(a,1,c,55);put(a-1,1,c,55);put(a+1,1,c,55);put(a,1,c-1,55);put(a,1,c+1,55);
    }
    void watchPost(int a,int c){
        for(int h=1;h<=5;h++){put(a,h,c,4);put(a+2,h,c,4);put(a,h,c+2,4);put(a+2,h,c+2,4);}        
        for(int i=0;i<=2;i++)for(int j=0;j<=2;j++)put(a+i,6,c+j,29);
        put(a+1,7,c+1,43);put(a+1,1,c+1,7);put(a+1,2,c+1,7);
    }
    void marketStall(int a,int c){
        for(int i=0;i<5;i++)for(int j=0;j<3;j++)put(a+i,0,c+j,20);
        put(a,1,c,4);put(a+4,1,c,4);put(a,1,c+2,4);put(a+4,1,c+2,4);
        for(int i=0;i<5;i++)for(int j=0;j<3;j++)put(a+i,3,c+j,(i+j)%2==0?12:41);
        put(a+2,1,c+1,57);
    }
    void cart(int a,int c){for(int i=-5;i<=5;i++)for(int j=-4;j<=4;j++){put(a+i,0,c+j,19);for(int h=1;h<=9;h++)blocks.remove(new Block(a+i,h,c+j));}for(int i=-3;i<=3;i++)for(int j=-1;j<=1;j++){put(a+i,1,c+j,28);put(a+i,5,c+j,39);if(j==-1||Math.abs(i)==3)for(int h=2;h<=4;h++)put(a+i,h,c+j,26);}for(int i:new int[]{-2,2})for(int j:new int[]{-2,2}){put(a+i,1,c+j,12);put(a+i,2,c+j,28);}put(a,2,c+1,57);put(a+4,1,c+1,4);put(a+4,2,c+1,44);}
    void merchantFaces(java.util.List<Face> faces){int id=0;for(int[] q:markets()){Mob m=new Mob(q[0]+.5,2,q[1]+.5,0);Color skin=id==0?new Color(116,153,87):id==1?new Color(170,122,88):new Color(124,116,154);Color robe=id==0?new Color(75,43,77):id==1?new Color(82,64,39):new Color(47,69,88);mobBox(m,faces,-.22,0,-.15,.44,.65,.3,robe);mobBox(m,faces,-.19,.65,-.16,.38,.35,.32,skin);mobBox(m,faces,-.35,.8,-.08,.16,.11,.15,skin);mobBox(m,faces,.19,.8,-.08,.16,.11,.15,skin);mobBox(m,faces,-.28,1,-.23,.56,.08,.46,robe);mobBox(m,faces,-.13,1.08,-.13,.26,.23,.26,robe); if(id==0){mobBox(m,faces,-.18,1.22,-.12,.12,.08,.12,new Color(212,219,178)); mobBox(m,faces,.06,1.22,-.12,.12,.08,.12,new Color(212,219,178));} else if(id==1){mobBox(m,faces,-.18,1.33,-.17,.42,.07,.34,new Color(66,37,22)); mobBox(m,faces,-.07,1.40,.16,.14,.10,.03,new Color(230,217,165));} else {mobBox(m,faces,-.16,1.32,-.16,.32,.10,.32,new Color(32,32,42)); mobBox(m,faces,-.08,1.18,.16,.16,.12,.03,new Color(233,215,188));} id++;}}
    void marketLabels(Graphics2D g,int w,int h){for(int[] q:markets()){Vec v=camera(q[0]+.5,5.8,q[1]+.5);if(v.z()>.2&&v.z()<45){int a=(int)(w/2+w*.68*v.x()/v.z()),b=(int)(h/2-w*.68*v.y()/v.z());g.setFont(new Font("Serif",Font.BOLD,22));g.setColor(new Color(23,17,24,225));g.fillRoundRect(a-36,b-23,72,30,8,8);g.setColor(new Color(246,209,108));g.drawString("SALE",a-28,b);}}if(nearMarket()){centered(g,"[ E ]  SALE — Tüccarla konuş",h/2+75,20,new Color(255,221,130));}}
    boolean onMapShape(int a,int c){
        double cx=villageSize/2.0, cz=villageSize/2.0;
        double dx=(a-cx)/(villageSize*.46), dz=(c-cz)/(villageSize*.46);
        double r=Math.sqrt(dx*dx+dz*dz);
        double noise=(Math.sin(a*.055)+Math.cos(c*.047)+Math.sin((a+c)*.028))*0.07;
        return r < .96 + noise;
    }
    void clearBox(int x1,int y1,int z1,int x2,int y2,int z2){
        for(int a=Math.min(x1,x2);a<=Math.max(x1,x2);a++)
            for(int b=Math.min(y1,y2);b<=Math.max(y1,y2);b++)
                for(int c=Math.min(z1,z2);c<=Math.max(z1,z2);c++)
                    blocks.remove(new Block(a,b,c));
    }
    void openHall(int a,int c,int w,int d,int wall,int roof){
        for(int i=-w;i<=w;i++)for(int j=-d;j<=d;j++){
            put(a+i,0,c+j,(Math.abs(i)==w||Math.abs(j)==d)?19:20);
            for(int h=1;h<=6;h++)if(Math.abs(i)==w||Math.abs(j)==d)put(a+i,h,c+j,wall);else blocks.remove(new Block(a+i,h,c+j));
        }
        clearBox(a-w+1,1,c-d+1,a+w-1,6,c+d-1);
        for(int i=-w;i<=w;i++)for(int j=-d;j<=d;j++){
            int md=Math.max(Math.abs(i)*2,Math.abs(j)*3);
            if(md <= Math.max(1,w*2-1)) put(a+i,7+Math.max(0,(w*2-md)/4),c+j,roof);
        }
    }
    void carveTunnelX(int x1,int x2,int zc,int floor){
        for(int a=Math.min(x1,x2);a<=Math.max(x1,x2);a++)for(int c=zc-2;c<=zc+2;c++){
            for(int b=floor;b<=1;b++) if(!blocks.containsKey(new Block(a,b,c))) put(a,b,c,b==floor?25:18);
            put(a,floor,c,19);
            for(int b=floor+1;b<=floor+3;b++) blocks.remove(new Block(a,b,c));
            put(a,floor+4,c,(Math.abs(c-zc)==2)?25:41);
            if(Math.abs(c-zc)==2)for(int b=floor+1;b<=floor+3;b++)put(a,b,c,25);
        }
    }
    void carveTunnelZ(int xc,int z1,int z2,int floor){
        for(int c=Math.min(z1,z2);c<=Math.max(z1,z2);c++)for(int a=xc-2;a<=xc+2;a++){
            for(int b=floor;b<=1;b++) if(!blocks.containsKey(new Block(a,b,c))) put(a,b,c,b==floor?25:18);
            put(a,floor,c,19);
            for(int b=floor+1;b<=floor+3;b++) blocks.remove(new Block(a,b,c));
            put(a,floor+4,c,(Math.abs(a-xc)==2)?25:41);
            if(Math.abs(a-xc)==2)for(int b=floor+1;b<=floor+3;b++)put(a,b,c,25);
        }
    }
    void tunnelRoom(int a,int c,int floor){
        for(int i=-5;i<=5;i++)for(int j=-5;j<=5;j++){
            if(i*i+j*j>28) continue;
            for(int b=floor;b<=1;b++) if(!blocks.containsKey(new Block(a+i,b,c+j))) put(a+i,b,c+j,b==floor?25:18);
            put(a+i,floor,c+j,(i*i+j*j>20)?41:19);
            for(int b=floor+1;b<=floor+4;b++) blocks.remove(new Block(a+i,b,c+j));
            if(i*i+j*j>20) for(int b=floor+1;b<=floor+3;b++) put(a+i,b,c+j,25);
        }
        put(a, floor+1, c, 43); put(a, floor+2, c, 44);
    }
    void tunnelEntrance(int a,int c,int dirX,int dirZ){
        for(int s=0;s<10;s++){
            int bx=a+dirX*s, bz=c+dirZ*s, by=-Math.min(4,s/2);
            for(int ox=-1;ox<=1;ox++)for(int oz=-1;oz<=1;oz++){
                int ax=bx + (dirZ!=0?ox:0), az=bz + (dirX!=0?oz:0);
                put(ax,by,az,19);
                for(int h=1;h<=5;h++) blocks.remove(new Block(ax,by+h,az));
            }
        }
    }
    void brokenRoad(int x1,int z1,int x2,int z2){
        for(int a=Math.min(x1,x2);a<=Math.max(x1,x2);a++) for(int c=Math.min(z1,z2);c<=Math.max(z1,z2);c++){
            if((a+c)%7==0) blocks.remove(new Block(a,0,c));
            else put(a,0,c,((a*17+c*9)%4==0)?20:19);
        }
    }
    void generateVillage(){
        overview=null; blocks.clear();openDoors.clear();houseOrigins.clear();
        int castleA=232, castleC=82, circusA=84, circusC=232, chapelA=148, chapelC=56;
        for(int i=0;i<villageSize;i++)for(int j=0;j<villageSize;j++){
            if(!onMapShape(i,j)) continue;
            boolean road=(Math.abs((i+7)%58-29)<=2)||(Math.abs((j+18)%61-30)<=2);
            put(i,-1,j,20); put(i,-2,j,18); put(i,-3,j,18); put(i,-4,j,18);
            int top=road?19:21;
            if(road && ((i*17+j*11)%23<5)) top=((i+j)&1)==0?20:18;
            put(i,0,j,top);
            if((i<16||j<18||i>villageSize-17||j>villageSize-14) && ((i+j)%11==0)) blocks.remove(new Block(i,0,j));
        }
        brokenRoad(25,144,110,149); brokenRoad(165,151,280,156); brokenRoad(146,24,151,110); brokenRoad(149,182,154,279);
        for(int baseA=18;baseA<villageSize-36;baseA+=56)for(int baseC=18+((baseA/56)%2)*7;baseC<villageSize-36;baseC+=59){
            if(!onMapShape(baseA+17,baseC+17)) continue;
            house(baseA+4,baseC+4,23); house(baseA+22,baseC+6,26); house(baseA+7,baseC+22,24);
            if((baseA+baseC)%3!=0) house(baseA+23,baseC+24,27);
            for(int[] t:new int[][]{{3,3},{12,11},{19,30},{30,16},{10,26}}) if(onMapShape(baseA+t[0],baseC+t[1])) tree(baseA+t[0],baseC+t[1]);
            if((baseA+baseC)%2==0) oddRing(baseA+17,baseC+17);
        }
        for(int[] m:markets()) cart(m[0],m[1]);
        openHall(chapelA,chapelC,10,7,25,41);
        for(int i=-8;i<=8;i++)for(int j=-5;j<=5;j++) if(Math.abs(i)==8||Math.abs(j)==5) put(chapelA+i,1,chapelC+j,25);
        for(int h=1;h<=15;h++)for(int i=-10;i<=10;i++)for(int j=-10;j<=10;j++) if(Math.abs(i)==10||Math.abs(j)==10){ if(!(h>7 && (Math.abs(i)>4||Math.abs(j)>4))) put(castleA+i,h,castleC+j,h%4==0?41:25); }
        for(int h=1;h<=7;h++){put(castleA-4,h,castleC-10,25);put(castleA+4,h,castleC-10,25);} clearBox(castleA-3,1,castleC-10,castleA+3,4,castleC-10);
        clearBox(castleA-7,1,castleC-7,castleA+7,10,castleC+7); put(castleA,1,castleC,43); put(castleA,2,castleC,44);
        for(int i=-13;i<=13;i++)for(int j=-13;j<=13;j++){
            double d=Math.hypot(i,j);
            if(d<=13){ put(circusA+i,0,circusC+j,d>11.6?19:23); clearBox(circusA+i,1,circusC+j,circusA+i,11,circusC+j); int roof=6+(int)Math.max(0,(12-d)*.75); if(d>4 && d<=12.8) put(circusA+i,roof,circusC+j,((i+j)&1)==0?39:12); }
        }
        for(int[] q:new int[][]{{-11,0},{11,0},{0,-11},{0,11},{-7,-7},{7,7}}) for(int h=1;h<=5;h++) put(circusA+q[0],h,circusC+q[1],4);
        crystalPit(62,196); watchPost(205,42); oddRing(104,98); oddRing(242,176); openHall(58,86,8,6,26,34); openHall(205,198,7,5,27,39); openHall(114,214,9,5,25,39);
        for(int[] cc:new int[][]{{24,24},{46,148},{112,66},{148,148},{180,244},{240,88},{267,228},{91,231},{225,201},{136,42}}){ if(onMapShape(cc[0],cc[1])){ put(cc[0],1,cc[1],43); put(cc[0],2,cc[1],44);} }
        carveTunnelX(34,268,150,-4); carveTunnelZ(150,30,270,-4); carveTunnelX(58,248,232,-4); carveTunnelZ(228,68,240,-4);
        tunnelRoom(150,150,-4); tunnelRoom(228,84,-4); tunnelRoom(84,232,-4); tunnelRoom(58,196,-4);
        tunnelEntrance(150,158,0,1); tunnelEntrance(228,94,0,1); tunnelEntrance(84,222,0,1); tunnelEntrance(58,140,0,1);
        clearBox(149,-3,149,151,-1,167); clearBox(227,-3,94,229,-1,104); clearBox(83,-3,228,85,-1,233); clearBox(57,-3,148,59,-1,151);
        placeLootChests();blocks.protectedBlock=this::marketProtected;
        x=32.5; y=1; z=32.5; yaw=Math.PI/4; pitch=.10; fallPeak=y;
    }

    void generatePracticeArena(){
        overview=null; blocks.clear();openDoors.clear();houseOrigins.clear();
        for(int a=0;a<42;a++)for(int c=0;c<42;c++){put(a,-1,c,18);put(a,0,c,(a<2||c<2||a>39||c>39)?25:19);}
        for(int a=5;a<37;a++){put(a,1,5,25);put(a,1,36,25);} for(int c=5;c<37;c++){put(5,1,c,25);put(36,1,c,25);}
        // central dueling ring
        for(int i=-6;i<=6;i++)for(int j=-6;j<=6;j++){double d=Math.hypot(i,j); if(d>4.5&&d<5.8) put(21+i,1,21+j,41);}
        // cover, arches and side platforms
        for(int h=1;h<=4;h++){put(10,h,10,25);put(31,h,10,25);put(10,h,31,25);put(31,h,31,25);}
        for(int a=14;a<=28;a++){put(a,1,14,25);if(a==14||a==28)put(a,2,14,25);put(a,1,28,25);if(a==14||a==28)put(a,2,28,25);}
        for(int c=16;c<=26;c+=10) for(int a=18;a<=24;a++) put(a,2,c,6);
        // gothic targets
        mobs.clear();
        for(int k=0;k<10;k++)mobs.add(new Mob(8.5+(k%5)*6,1,9.5+(k/5)*21,k%4));
        // Separate training chamber, west of arena.
        for(int a=0;a<=7;a++)for(int c=17;c<=25;c++){put(a,0,c,19);for(int h=1;h<=4;h++){if(a==0||a==7||c==17||c==25){if(a==7&&c>=20&&c<=22&&h<=3)blocks.remove(new Block(a,h,c));else put(a,h,c,25);}else blocks.remove(new Block(a,h,c));}put(a,5,c,41);}
        for(int a=1;a<=20;a++)for(int c=20;c<=22;c++)for(int h=1;h<=3;h++)blocks.remove(new Block(a,h,c));
        for(int a=1;a<=19;a++)put(a,0,21,43);
        trainingRespawn=0;spawnTraining();cart(21,7);house(32,18,25);house(11,24,25);
        // A guaranteed chest inside the test room, separate from the stationary target.
        put(3,1,19,57);put(3,1,23,57);
        placeLootChests();
        for(int[] h:houseOrigins){openDoors.add(new Block(h[0]+3,1,h[1]));openDoors.add(new Block(h[0]+3,2,h[1]));}
        // Start at the entrance, with both target and loot room in walking distance.
        blocks.protectedBlock=this::marketProtected;x=8.5;y=1;z=21.5;yaw=-Math.PI/2;pitch=.0;vy=0;dead=false;grounded=true;
        chat("[V20] Test hedefi önünde. Odada 2 sandık var. Q + sol tık basılı tut.");
    }
    void reset(){
        resetMob();
        blocks.clear();openDoors.clear();crouching=false;paused=false;settings=false;rockets.clear();blasts.clear();cooldown=0;shots=0;destroyed=0;
        for(int i=0;i<15;i++)for(int j=0;j<15;j++)blocks.put(new Block(i,0,j),0);
        selected=0; swing=0; walkPhase=0; stepDistance=0;inventory=false;drag=-1;dragSlot=-1;
        x=7.5;y=1;z=7.5;yaw=0;pitch=.25;vy=0;dead=false;grounded=true;keys.clear();resetVitals();if(village)generateVillage();else if(practice)generatePracticeArena();
    }
    void releaseMouse(){captured=false;mouse=null;setCursor(Cursor.getDefaultCursor());}
    void centerMouse(){if(robot==null||!isShowing())return;Point p=getLocationOnScreen();robot.mouseMove(p.x+getWidth()/2,p.y+getHeight()/2);}
    void captureMouse(){if(robot==null||inventory||dead||paused||marketDialog!=null)return;captured=true;mouse=null;setCursor(blank);centerMouse();}
    void toggleInventory(){inventory=!inventory;keys.removeIf(k->k!=KeyEvent.VK_E);drag=-1;dragSlot=-1;if(inventory)releaseMouse();else captureMouse();}
    void look(MouseEvent e){
        pointer=e.getPoint();if(inventory||dead||paused||chatOpen)return;
        if(captured){int dx=e.getX()-getWidth()/2,dy=e.getY()-getHeight()/2;if(dx==0&&dy==0)return;yaw+=dx*sensitivity;pitch=Math.max(-1.55,Math.min(1.55,pitch+dy*sensitivity));centerMouse();}
        else if(robot==null){if(mouse!=null){yaw+=(e.getX()-mouse.x)*sensitivity;pitch=Math.max(-1.55,Math.min(1.55,pitch+(e.getY()-mouse.y)*sensitivity));}mouse=e.getPoint();}
    }
    int invSize(){return Math.min(43,(getHeight()-170)/invRows()); }
    int invRows(){return (palette.length+9)/10;}
    int invLeft(){return (getWidth()-10*invSize())/2;}
    int invTop(){return (getHeight()-(invRows()*invSize()+110))/2+35;}
    int barTop(){return invTop()+invRows()*invSize()+34;}
    int slotAt(Point p){int left=(getWidth()-53*8)/2,top=barTop();if(p.x<left||p.x>=left+424||p.y<top||p.y>=top+53)return -1;return (p.x-left)/53;}
    int inventoryType(int cell){if(creative)return cell<palette.length&&!removed(cell)?cell:-1;for(int i=0;i<stock.length;i++)if(i!=EMPTY&&!removed(i)&&stock[i]>0){if(cell--==0)return i;}return -1;}
    int catalogAt(Point p){int a=p.x-invLeft(),b=p.y-invTop(),n=invSize();if(a<0||b<0||a>=10*n||b>=invRows()*n)return -1;int i=b/n*10+a/n;return inventoryType(i);}
    boolean characterTab=false;
    Rectangle characterButton(){return new Rectangle(invLeft()-76,invTop(),60,60);}
    Rectangle trashButton(){return new Rectangle(invLeft()-76,invTop()+72,60,60);}
    void beginDrag(Point p){if(characterButton().contains(p)){characterTab=!characterTab;return;}if(trashButton().contains(p))return;if(characterTab&&slotAt(p)<0)return;dragSlot=slotAt(p);drag=dragSlot>=0?slots[dragSlot]:catalogAt(p);if(drag>=0&&!owned(drag))drag=-1;}
    void finishDrag(Point p){int target=slotAt(p);if(drag>=0&&drag!=EMPTY&&trashButton().contains(p)){if(!creative){stock[drag]=0;for(int i=0;i<8;i++)if(slots[i]==drag)slots[i]=EMPTY;}else if(dragSlot>=0)slots[dragSlot]=EMPTY;}else if(drag>=0&&target>=0){if(dragSlot>=0)slots[dragSlot]=slots[target];slots[target]=drag;selected=target;}drag=-1;dragSlot=-1;}
    void inventoryPanel(Graphics2D g,int w,int h){
        g.setColor(new Color(0,0,0,155));g.fillRect(0,0,w,h);
        int left=invLeft(),top=invTop(),n=invSize(),bt=barTop();g.setColor(new Color(205,208,210));g.fillRoundRect(w/2-235,top-43,470,bt-top+112,12,12);
        g.setFont(new Font("SansSerif",Font.BOLD,18));g.setColor(new Color(45,45,45));g.drawString(creative?"Yaratıcı envanter":"Hayatta kalma envanteri",left,top-17);
        for(Rectangle r:new Rectangle[]{characterButton(),trashButton()}){g.setColor(new Color(54,65,76));g.fillRoundRect(r.x,r.y,r.width,r.height,8,8);g.setColor(Color.WHITE);g.drawRoundRect(r.x,r.y,r.width,r.height,8,8);}Rectangle cr=characterButton(),tr=trashButton();g.setColor(new Color(220,180,145));g.fillRect(cr.x+23,cr.y+7,14,14);g.setColor(new Color(43,140,155));g.fillRect(cr.x+17,cr.y+23,26,22);g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,10));g.drawString("Karakter",cr.x+7,cr.y+55);g.fillRect(tr.x+16,tr.y+20,28,24);g.fillRect(tr.x+12,tr.y+15,36,4);g.fillRect(tr.x+25,tr.y+10,10,5);g.drawString("Çöp",tr.x+18,tr.y+55);
        if(characterTab){g.setColor(new Color(65,70,78));g.fillRoundRect(left,top,10*n,invRows()*n,10,10);g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,17));g.drawString("Karakter | Can: "+health+" / "+maxHealth(),left+16,top+26);g.drawString(creative?"Yaratıcı":"Hayatta kalma",left+16,top+49);int cx=left+75,cy=top+75;g.setColor(new Color(220,180,145));g.fillRect(cx,cy,42,42);g.setColor(ArenaNet.coat(skinId));g.fillRect(cx-8,cy+42,58,64);g.setColor(ArenaNet.head(skinId));g.fillRect(cx,cy,42,20);g.setColor(new Color(45,52,66));g.fillRect(cx,cy+106,19,56);g.fillRect(cx+23,cy+106,19,56);String[] armor={"Kask","Göğüslük","Pantolon","Bot"};for(int i=0;i<4;i++){int yy=top+62+i*43;g.setColor(new Color(110,117,125));g.fillRect(left+180,yy,38,38);g.setColor(Color.WHITE);g.drawRect(left+180,yy,38,38);g.drawString(armor[i]+" : boş",left+225,yy+24);}g.drawString(skinNames[skinId]+" | Eldeki: "+names[active()],left+14,top+invRows()*n-20);}else for(int cell=0;cell<invRows()*10;cell++){int i=inventoryType(cell);int a=left+cell%10*n,b=top+cell/10*n;g.setColor(new Color(100,105,110));g.fillRect(a,b,n-2,n-2);g.setColor(new Color(180,185,190));g.drawRect(a,b,n-3,n-3);if(i<0)continue;item(g,a+n/2,b+n/3,n*2/3,i);if(!owned(i)){g.setColor(new Color(0,0,0,175));g.fillRect(a,b,n-2,n-2);}else if(!creative&&i!=64){g.setColor(Color.WHITE);g.drawString(""+stock[i],a+2,b+n-4);}}
        int bar=(w-424)/2;g.setColor(Color.DARK_GRAY);g.setFont(new Font("SansSerif",Font.BOLD,12));g.drawString("Aşağıya sürükle  |  E: kapat",bar,bt-9);
        for(int i=0;i<8;i++){int a=bar+i*53;g.setColor(new Color(80,83,87));g.fillRect(a,bt,51,51);item(g,a+25,bt+18,31,slots[i]);g.setColor(Color.WHITE);g.drawString(""+(i+1),a+4,bt+12);}
        int hover=characterTab?-1:catalogAt(pointer);if(hover<0){int q=slotAt(pointer);if(q>=0)hover=slots[q];}
        if(drag>=0)item(g,pointer.x,pointer.y,35,drag);
        else if(hover>=0){String t=names[hover];int tw=g.getFontMetrics().stringWidth(t);int a=Math.min(w-tw-12,pointer.x+12),b=Math.min(h-8,pointer.y+25);g.setColor(new Color(20,20,25,235));g.fillRoundRect(a-4,b-15,tw+10,21,5,5);g.setColor(Color.WHITE);g.drawString(t,a,b);}
    }
    boolean collides(double a,double b,double c){
        for(int i=(int)Math.floor(a-radius);i<=(int)Math.floor(a+radius-1e-7);i++)
            for(int j=(int)Math.floor(b+1e-7);j<=(int)Math.floor(b+body()-1e-7);j++)
                for(int k=(int)Math.floor(c-radius);k<=(int)Math.floor(c+radius-1e-7);k++)
                    for(Shape q:shapes(new Block(i,j,k)))if(a+radius>i+q.x()+1e-7&&a-radius<i+q.x()+q.w()-1e-7&&b+body()>j+q.y()+1e-7&&b<j+q.y()+q.h()-1e-7&&c+radius>k+q.z()+1e-7&&c-radius<k+q.z()+q.d()-1e-7)return true;
        return false;
    }
    boolean key(int k){return keys.contains(k);}
    boolean supported(double a,double c){return collides(a,y-.08,c);}
    void move(double dx,double dz){
        double a=x+dx,c=z+dz;
        if(crouching&&sliding==0&&grounded&&!supported(a,c))return;
        if(!collides(a,y,c)){x=a;z=c;}
        else if(grounded&&!collides(a,y+.51,c)&&collides(a,y-.02,c)&&(!crouching||collides(a,y+.45,c))){x=a;y+=.51;z=c;}
    }
    boolean thirdPerson=false;
    int climbTick=0; double climbX,climbY,climbZ,climbTX,climbTY,climbTZ;
    double camX,camY,camZ; boolean rendering=false;
    boolean startClimb(double dx,double dz){
        if(!grounded||flying||crouching||!key(KeyEvent.VK_SPACE)||Math.hypot(dx,dz)<.01)return false;
        double len=Math.hypot(dx,dz), ux=dx/len,uz=dz/len;
        if(!collides(x+ux*.35,y,z+uz*.35))return false;
        for(int rise=1;rise<=2;rise++)for(double d=.6;d<=1.65;d+=.15){
            double a=x+ux*d,c=z+uz*d,b=y+rise;
            if(collides(a,b,c)||!collides(a,b-.07,c))continue;
            boolean clear=true;
            for(double h=.1;h<=rise+.01;h+=.1)if(collides(x,y+h,z)){clear=false;break;}
            for(double q=.05;q<=1.001;q+=.05)if(collides(x+(a-x)*q,b,z+(c-z)*q)){clear=false;break;}
            if(!clear)continue;
            climbX=x;climbY=y;climbZ=z;climbTX=a;climbTY=b;climbTZ=c;climbTick=1;vy=0;sound(2);return true;
        }return false;
    }
    void advanceClimb(){
        double t=climbTick/24.0, a=Math.min(1,t/.60), b=Math.max(0,(t-.60)/.40);a=a*a*(3-2*a);b=b*b*(3-2*b);
        double nx=climbX+(climbTX-climbX)*b,ny=climbY+(climbTY-climbY)*a,nz=climbZ+(climbTZ-climbZ)*b;
        if(collides(nx,ny,nz)){climbTick=0;return;}
        x=nx;y=ny;z=nz;vy=0;fallPeak=y;grounded=false;
        if(++climbTick>24){climbTick=0;grounded=true;sound(2);}
    }
    void setupCamera(){camX=x;camY=y+eye();camZ=z;if(!thirdPerson||intro>0)return;
        double dx=-Math.sin(yaw)*Math.cos(pitch)*4.2+Math.cos(yaw)*.85,dy=Math.sin(pitch)*4.2+.35,dz=-Math.cos(yaw)*Math.cos(pitch)*4.2-Math.sin(yaw)*.85;
        for(double t=.04;t<=1.001;t+=.04){double a=x+dx*t,b=y+eye()+dy*t,c=z+dz*t; if(inside(new Block((int)Math.floor(a),(int)Math.floor(b),(int)Math.floor(c)),a,b,c))break;camX=a;camY=b;camZ=c;}
    }
    long lastTick=0;
    void tick(){
        if(intro>0){introTick();return;}if(net!=null)net.tick(this);if(chatOpen){keys.clear();leftHeld=false;sprint=false;}if(classCooldown>0)classCooldown--;if(abilityWait>0)abilityWait--;if(skinId==1)abilityWait=(int)Math.max(0,(iceReady-System.nanoTime()+15999999)/16000000);if(iceVisual>0)iceVisual--;if(stunned>0){stunned--;keys.clear();leftHeld=false;}if(marketDialog!=null){keys.clear();leftHeld=false;if(dead||!nearMarket())marketDialog.dispose();}if(practice&&mobs.stream().filter(m->!m.training).count()<10&&mobRandom.nextInt(100)==0){double a=8.5+mobRandom.nextInt(26),c=9.5+mobRandom.nextInt(24);if(mobSafe(a,1,c)&&!mobOccupied(a,1,c))mobs.add(new Mob(a,1,c,mobRandom.nextInt(6)));}if(flash>0)flash--;if(achieveTicks>0)achieveTicks--;if(deathAnim>0)deathAnim--;if(!paused&&!dead&&!inventory&&!practice&&!matchOver&&((System.nanoTime()-matchStart)/1_000_000_000L)>=matchSeconds)matchOver=true; if(--howlTicks<=0&&village){sound(8);howlTicks=780+mobRandom.nextInt(700);}
        if(dead||inventory||paused){leftHeld=false;sprint=false;mining=null;breakTicks=0;return;}
        renewVillage();renewLoot();updateDrops();updateRockets();updateMob();updateBlade();if(dead)return;damageFlash=Math.max(0,damageFlash-1);
        if(gunFlash>0)gunFlash--;if(leftHeld&&active()==UZI)shootUzi();miningTick();
        if(dashWait>0)dashWait--;if(slideWait>0)slideWait--;if(sliding>0){sliding--;if(sliding==0&&collides(x,y,z))sliding=1;}
        boolean old=crouching;crouching=!flying&&(key(KeyEvent.VK_CONTROL)||sliding>0);if(old&&!crouching&&collides(x,y,z))crouching=true;
        if(key(KeyEvent.VK_LEFT))yaw-=.035;
        if(key(KeyEvent.VK_RIGHT))yaw+=.035;
        if(key(KeyEvent.VK_UP))pitch=Math.max(-1.55,pitch-.035);
        if(key(KeyEvent.VK_DOWN))pitch=Math.min(1.55,pitch+.035);
        double f=(key(KeyEvent.VK_W)?1:0)-(key(KeyEvent.VK_S)?1:0);
        double s=(key(KeyEvent.VK_D)?1:0)-(key(KeyEvent.VK_A)?1:0);
        double speed=(flying?.17:crouching?.04:sprint?.26:.165)/Math.max(1,Math.hypot(f,s));
        swing=Math.max(0,swing-.10);
        if(grounded && (f!=0 || s!=0)) walkPhase+=.18;
        double dx=(Math.sin(yaw)*f+Math.cos(yaw)*s)*speed;
        double dz=(Math.cos(yaw)*f-Math.sin(yaw)*s)*speed;
        if(sliding>0){dx=Math.sin(slideYaw)*.23;dz=Math.cos(slideYaw)*.23;}if(dash>0){dx+=Math.cos(yaw)*dashDir*.28;dz-=Math.sin(yaw)*dashDir*.28;dash--;}
        if(climbTick>0){advanceClimb();return;}if(startClimb(dx,dz)){advanceClimb();return;}
        double ox=x,oz=z;move(dx,0);move(0,dz);if(!flying){move(knockX,0);move(0,knockZ);}knockX*=.85;knockZ*=.85;
        if(grounded){stepDistance+=Math.hypot(x-ox,z-oz);if(stepDistance>=1.6){sound(2);stepDistance=0;}}
        if(flying){double delta=(key(KeyEvent.VK_SPACE)?.14:0)-(key(KeyEvent.VK_CONTROL)?.14:0);if(!collides(x,y+delta,z))y+=delta;grounded=false;fallPeak=y;vy=0;if(y< -15){y=18;}return;}
        if(grounded)fallPeak=y;
        if(grounded&&key(KeyEvent.VK_SPACE)){vy=.21;grounded=false;}
        vy=Math.max(-.45,vy-.0105);
        int steps=Math.max(1,(int)Math.ceil(Math.abs(vy)/.02));
        double step=vy/steps;grounded=false;
        for(int i=0;i<steps;i++){
            if(collides(x,y+step,z)){if(step<0)grounded=true;vy=0;break;}
            y+=step;
        }
        fallPeak=Math.max(fallPeak,y);
        if(grounded){double fall=fallPeak-y;if(fall>3.05)damage((int)Math.ceil(fall-3.05),"Düşme hasarı nedeniyle öldün.");fallPeak=y;}
        if(y< -15){if(creative){y=18;vy=0;flying=true;fallPeak=y;}else die("Boşluğa düştün.");}
    }
    Hit ray(){
        Block prev=null;
        for(double t=.05;t<=5;t+=.025){
            Block b=new Block((int)Math.floor(x+Math.sin(yaw)*Math.cos(pitch)*t),(int)Math.floor(y+eye()-Math.sin(pitch)*t),(int)Math.floor(z+Math.cos(yaw)*Math.cos(pitch)*t));
            if(inside(b,x+Math.sin(yaw)*Math.cos(pitch)*t,y+eye()-Math.sin(pitch)*t,z+Math.cos(yaw)*Math.cos(pitch)*t))return new Hit(b,prev);
            if(!blocks.containsKey(b))prev=b;
        }
        return null;
    }
    Vec camera(double a,double b,double c){
        a-=rendering?camX:x;b-=rendering?camY:y+eye();c-=rendering?camZ:z;
        double xx=a*Math.cos(yaw)-c*Math.sin(yaw), zz=a*Math.sin(yaw)+c*Math.cos(yaw);
        return new Vec(xx,b*Math.cos(pitch)+zz*Math.sin(pitch),zz*Math.cos(pitch)-b*Math.sin(pitch));
    }
    java.util.List<Vec> clip(Vec[] v){
        java.util.List<Vec> out=new ArrayList<>();
        for(int i=0;i<v.length;i++){
            Vec a=v[i],b=v[(i+1)%v.length];boolean aa=a.z()>=.06,bb=b.z()>=.06;
            if(aa)out.add(a);
            if(aa!=bb){double t=(.06-a.z())/(b.z()-a.z());out.add(new Vec(a.x()+(b.x()-a.x())*t,a.y()+(b.y()-a.y())*t,.06));}
        }
        return out;
    }
    final int[][] dirs={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
    final int[][][] corners={{{1,0,0},{1,1,0},{1,1,1},{1,0,1}},{{0,0,0},{0,0,1},{0,1,1},{0,1,0}},{{0,1,0},{0,1,1},{1,1,1},{1,1,0}},{{0,0,0},{1,0,0},{1,0,1},{0,0,1}},{{0,0,1},{1,0,1},{1,1,1},{0,1,1}},{{0,0,0},{0,1,0},{1,1,0},{1,0,0}}};
    Color shade(Color c,double factor){
        return new Color(Math.min(255,(int)(c.getRed()*factor)),Math.min(255,(int)(c.getGreen()*factor)),Math.min(255,(int)(c.getBlue()*factor)),c.getAlpha());
    }
    final double[] lighting={.72,.82,1.0,.48,.88,.65};
    void poly(Graphics2D g,Color c,int... xy){
        Polygon p=new Polygon();for(int i=0;i<xy.length;i+=2)p.addPoint(xy[i],xy[i+1]);
        g.setColor(c);g.fillPolygon(p);g.setColor(shade(c,.72));g.drawPolygon(p);
    }
    void cube(Graphics2D g,int x,int y,int size,Color c){
        int a=size/2,b=size/4;
        poly(g,shade(c,1.08),x-a,y,x,y-b,x+a,y,x,y+b);
        poly(g,shade(c,.68),x-a,y,x,y+b,x,y+b+size/2,x-a,y+size/2);
        poly(g,shade(c,.86),x,y+b,x+a,y,x+a,y+size/2,x,y+b+size/2);
    }
    void item(Graphics2D g,int x,int y,int size,int type){
        if(removed(type))return;
        if(type==SWORD||type==ROSE||type==WHIP){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.scale(size/60.0,size/60.0);t.rotate(.5);if(type==SWORD){t.setColor(new Color(202,205,220));t.fillPolygon(new int[]{-5,0,5,5,-5},new int[]{-35,-43,-35,12,12},5);t.setColor(new Color(177,139,64));t.fillRect(-15,9,30,6);t.setColor(new Color(78,53,40));t.fillRect(-4,15,8,18);}else if(type==ROSE){t.setColor(new Color(58,120,54));t.fillRect(-2,-15,4,49);t.fillOval(-14,6,15,8);t.setColor(new Color(159,29,68));t.fillOval(-17,-36,34,30);t.setColor(new Color(230,70,118));t.fillOval(-9,-30,18,15);}else{t.setColor(new Color(155,96,55));t.setStroke(new BasicStroke(5));t.drawArc(-26,-35,46,42,10,260);t.drawLine(-7,0,0,30);}t.dispose();return;}

        if(type==UZI){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.scale(size/48.0,size/48.0);t.setColor(new Color(43,50,58));t.fillRect(-24,-10,43,18);t.fillRect(19,-5,9,6);t.fillRect(-5,8,9,16);t.setColor(new Color(91,101,111));t.fillRect(-21,-8,35,4);t.fillRect(-20,-14,7,4);t.dispose();return;}
        if(type==66||type==67||type==68){int u=Math.max(1,size/12);g.setColor(new Color(205,225,235));g.fillRect(x-2*u,y-5*u,4*u,2*u);g.fillRect(x-u,y-3*u,2*u,2*u);g.fillRect(x-3*u,y-u,6*u,6*u);g.setColor(type==66?new Color(220,45,85):type==67?new Color(80,210,90):new Color(155,65,230));g.fillRect(x-2*u,y,4*u,4*u);g.setColor(Color.WHITE);g.fillRect(x-2*u,y,u,2*u);return;}
        if(type==70||type==72){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.scale(size/12.0,size/12.0);t.rotate(.65);t.setColor(new Color(115,75,40));t.fillRect(-1,-2,2,8);t.setColor(type==70?new Color(75,185,245):new Color(160,170,180));t.fillRect(-4,-5,8,2);t.fillRect(-4,-3,2,2);t.fillRect(2,-3,2,2);if(type==70){t.setColor(new Color(185,245,255));t.fillRect(-2,-7,4,4);}t.dispose();return;}
        if(type==ROCKET){g.setColor(new Color(90,100,110));g.fillRect(x-size/7,y-size/3,size/3,size*2/3);g.setColor(new Color(245,190,75));g.fillRect(x-size/7,y-size/3,size/3,size/5);return;}
        if(type>=66){g.setColor(palette[type]);g.fillOval(x-size/3,y-size/3,size*2/3,size*2/3);g.setColor(Color.WHITE);g.drawOval(x-size/3,y-size/3,size*2/3,size*2/3);g.drawString(""+(type-65),x-5,y+4);return;}
        if(type==EGG){g.setColor(new Color(222,183,142));g.fillOval(x-size/3,y-size/2,size*2/3,size);g.setColor(new Color(97,62,42));g.fillOval(x-size/5,y-size/4,size/5,size/5);g.fillOval(x+size/12,y+size/8,size/5,size/5);return;}
        if(type==EMPTY){
            g.setColor(new Color(70,56,42));
            g.drawRoundRect(x-size/3,y-size/4,size*2/3,size/2,8,8);
            g.drawLine(x-size/4,y+size/8,x+size/4,y-size/8);
            return;
        }
        Color c=palette[type];int a=size/2;
        if(type==BAZOOKA){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.scale(size/48.0,size/48.0);t.rotate(-.35);t.setColor(new Color(46,57,44));t.fillRoundRect(-24,-8,48,17,5,5);t.setColor(new Color(113,145,81));t.fillRect(-16,-7,27,13);t.setColor(new Color(28,34,30));t.fillRect(12,-10,10,21);t.fillRect(-8,8,7,12);t.setColor(new Color(190,135,53));t.fillRect(-20,-7,5,13);t.dispose();}
        else if(type==SABER){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.scale(size/48.0,size/48.0);t.rotate(.55);t.setColor(new Color(35,220,255,80));t.fillRoundRect(-8,-36,16,43,12,12);t.setColor(new Color(35,220,255));t.fillRoundRect(-4,-35,8,40,8,8);t.setColor(Color.WHITE);t.fillRoundRect(-2,-34,4,38,4,4);t.setColor(new Color(55,65,75));t.fillRoundRect(-5,3,10,20,3,3);t.dispose();}
        else if(type==VORTEX){g.setColor(new Color(58,21,95));g.fillOval(x-a,y-a,size,size);g.setColor(c);g.drawOval(x-a+2,y-a+2,size-4,size-4);g.fillOval(x-a/2,y-a/2,a,a);g.setColor(Color.WHITE);g.fillOval(x-2,y-2,4,4);}
        else if(type==WAND){Graphics2D t=(Graphics2D)g.create();t.translate(x,y);t.rotate(.4);t.setColor(new Color(100,68,36));t.fillRoundRect(-size/12,-size/2,size/6,size,4,4);t.setColor(c);t.fillOval(-size/5,-size*3/5,size*2/5,size*2/5);t.dispose();}
        else if(type==5){g.setColor(c);g.fillRect(x-a/2,y-a,size/2,size);g.setColor(shade(c,.55));g.drawRect(x-a/2,y-a,size/2,size);g.drawLine(x-a/2,y,x+a/2,y);g.setColor(Color.YELLOW);g.fillOval(x+a/3,y,Math.max(2,size/12),Math.max(2,size/12));}
        else if(type==6){cube(g,x,y,size,new Color(160,225,245,100));g.setColor(new Color(235,255,255));g.drawLine(x-a,y,x,y-a/2);g.drawLine(x,y-a/2,x+a,y);}
        else if(type==7){cube(g,x,y+a/2,size,c);cube(g,x+a/4,y-a/4,size/2,c);}
        else cube(g,x,y,size,c);
    }
    void hand(Graphics2D g,int w,int h){
        Graphics2D t=(Graphics2D)g.create();
        double scale=Math.min(w/960.0,h/640.0)*1.15;
        t.translate(w,h);
        t.scale(scale,scale);
        double swingEase=Math.sin(swing*Math.PI);
        double swingArc=Math.sin(swing*Math.PI*.5);
        double bobY=Math.sin(walkPhase)*4-swingEase*16;
        double bobX=Math.cos(walkPhase*.5)*2;
        double jumpLift=!grounded?(-vy*42+Math.min(14,Math.max(0,(fallPeak-y))*2.2)):0;
        t.translate(bobX,bobY-jumpLift-(climbTick>0?Math.sin(climbTick*Math.PI/24)*55:0));
        if(!grounded)t.rotate(Math.max(-.14,Math.min(.14,-vy*.32)));

        if(skinId==1&&abilityBought){Graphics2D lt=(Graphics2D)t.create();lt.translate(-30+swingEase*8,-8-swingEase*6);lt.rotate(-0.12-swingArc*.45);glove(lt,-445,-125-(iceVisual>0?Math.sin(iceVisual*Math.PI/24)*90:0),2.6);lt.dispose();}
        if(active()==EMPTY){
            Graphics2D ht=(Graphics2D)t.create();
            ht.translate(-18+swingEase*18,-12+swingEase*8);
            ht.rotate(-0.12-swingArc*.82);
            Color sleeveMain=ArenaNet.coat(skinId), sleeveSide=shade(sleeveMain,.7);
            Color skinFront=ArenaNet.head(skinId), skinSide=shade(skinFront,.75), skinTop=shade(skinFront,1.25);
            poly(ht,sleeveMain,-250,-88,-120,-88,-120,40,-250,40);
            poly(ht,sleeveSide,-120,-88,-70,-122,-70,6,-120,40);
            poly(ht,shade(sleeveMain,1.08),-250,-88,-205,-122,-70,-122,-120,-88);
            poly(ht,skinFront,-250,-218,-120,-218,-120,-88,-250,-88);
            poly(ht,skinSide,-120,-218,-70,-252,-70,-122,-120,-88);
            poly(ht,skinTop,-250,-218,-205,-252,-70,-252,-120,-218);
            ht.dispose();

        }else if(active()==SWORD||active()==ROSE||active()==WHIP||active()==70){
            Graphics2D wt=(Graphics2D)t.create();
            wt.translate(20+swingEase*42,-12+swingEase*34);
            wt.rotate(-0.20-swingArc*1.28);
            item(wt,-150,-230,260,active());
            wt.dispose();
        }else if(active()==UZI){
            Graphics2D r=(Graphics2D)t.create();
            r.translate(swingEase*20,-swingEase*10);r.rotate(-0.06-swingArc*.45);item(r,-235,-145,210,UZI);r.dispose();
            Graphics2D l=(Graphics2D)t.create();
            l.translate(-12+swingEase*10,-6+swingEase*6);l.rotate(0.10+swingArc*.18);item(l,-490,-145,210,UZI);l.dispose();
            if(gunFlash>0){t.setColor(new Color(255,220,95,210));t.fillOval(-140,-164,40,28);t.fillOval(-395,-164,40,28);}
        }else if(active()==BAZOOKA){
            Graphics2D wt=(Graphics2D)t.create();
            wt.translate(-18-swingEase*42,8+swingEase*12);
            wt.rotate(-0.14-swingArc*.22);
            item(wt,-245,-165,360,BAZOOKA);
            wt.dispose();
        }else if(active()==SABER&&!bladeFlying){
            Graphics2D wt=(Graphics2D)t.create();
            wt.translate(16+swingEase*26,-18+swingEase*32);
            wt.rotate(0.24-swingArc*1.42);
            item(wt,-165,-255,285,SABER);
            wt.dispose();
        }else if(active()==SABER){
            // blade is airborne
        }else if(active()==VORTEX){
            Graphics2D wt=(Graphics2D)t.create();
            wt.translate(12+swingEase*34,-8+swingEase*18);
            wt.rotate(0.12+swingArc*.86);
            item(wt,-150,-195,150,VORTEX);
            wt.dispose();
        }else if(active()==WAND){
            Graphics2D wt=(Graphics2D)t.create();
            wt.translate(18+swingEase*22,-12+swingEase*26);
            wt.rotate(0.32-swingArc*1.10);
            item(wt,-155,-235,270,WAND);
            wt.dispose();
        }else{
            Graphics2D wt=(Graphics2D)t.create();
            wt.translate(15+swingEase*26,-8+swingEase*16);
            wt.rotate(-0.10-swingArc*.72);
            item(wt,-160,-175,215,active());
            wt.dispose();
        }
        t.dispose();
    }
    void healthHUD(Graphics2D original,int actualW,int actualH){
        double ui=Math.max(1,Math.min(actualW/1100.0,actualH/680.0)); Graphics2D g=(Graphics2D)original.create();g.scale(ui,ui);int w=(int)(actualW/ui),h=(int)(actualH/ui);
        g.setFont(new Font("SansSerif",Font.BOLD,16));int a=24,b=h-95;g.setColor(new Color(15,17,26,225));g.fillRoundRect(a-8,b-25,255,90,12,12);g.setColor(new Color(100,166,215));g.fillRect(a,b,230*armor/100,9);g.setColor(Color.WHITE);g.drawString("ZIRH  "+armor,a,b-7);g.setColor(new Color(138,34,53));g.fillRect(a,b+24,230,20);g.setColor(new Color(223,64,79));g.fillRect(a,b+24,230*health/maxHealth(),20);g.setColor(Color.WHITE);g.drawString("CAN  "+health+" / "+maxHealth(),a+6,b+40);
        g.setColor(new Color(15,17,26,225));g.fillRoundRect(w-205,h-105,185,80,12,12);g.setColor(new Color(231,190,97));g.drawString("KREDİ  "+credits+"  |  ♦ "+stock[37],w-190,h-82);g.setColor(Color.WHITE);g.drawString("LVL "+level()+"  |  KILL "+kills,w-190,h-57);g.setColor(new Color(115,155,203));g.fillRect(w-190,h-44,160*(xp%100)/100,6);
        int cx=w/2,cy=h-65;boolean ready=creative||ultKills>=5;g.setColor(new Color(20,20,32,230));g.fillOval(cx-36,cy-36,72,72);g.setColor(ready?new Color(246,205,104):new Color(105,112,135));g.setStroke(new BasicStroke(4));g.drawArc(cx-36,cy-36,72,72,90,-360*Math.min(5,creative?5:ultKills)/5);g.setStroke(new BasicStroke(1));hudCentered(g,"X",w,cy+5,22);hudCentered(g,ready?"ULTİN HAZIR":ultKills+" / 5",w,cy+53,15);
        if(skinId==3||active()==BAZOOKA||active()==UZI||active()==70){
            int cap=active()==70?3:5, count=active()==70?iceCharges:active()==UZI?stock[ROCKET]:rocketAmmo;
            int ax=18, ay=h-210;g.setColor(new Color(15,17,26,235));g.fillRoundRect(ax,ay,230,54,10,10);
            g.setColor(new Color(240,210,150));g.drawString((active()==70?"BUZ YÜKÜ":active()==UZI?"MERMİ":"ROKET")+"  "+(creative?"∞":count+" / "+cap),ax+12,ay+19);
            for(int i=0;i<cap;i++){g.setColor(creative||i<count?new Color(225,180,83):new Color(65,68,81));g.fillRoundRect(ax+12+i*36,ay+25,29,10,4,4);}
            g.setColor(new Color(95,156,202));g.fillRect(ax+12,ay+42,(int)(180*(1-Math.min(65,cooldown)/65.0)),4);
        }
        if(village||practice){int m=205,l=18,t=18,size=practice?42:villageSize;g.setColor(new Color(20,23,31,235));g.fillRoundRect(l-6,t-6,m+12,m+12,10,10);g.fillRect(l,t,m,m);g.drawImage(mapImage(),l,t,m,m,null);g.setColor(new Color(88,94,107));for(int i=0;i<=4;i++){g.drawLine(l+i*m/4,t,l+i*m/4,t+m);g.drawLine(l,t+i*m/4,l+m,t+i*m/4);}g.setColor(new Color(241,194,83));for(int[] q:markets())g.fillRect(l+q[0]*m/size-4,t+q[1]*m/size-4,8,8);if(!practice){g.setColor(new Color(195,40,40));g.fillRect(l+232*m/size-4,t+82*m/size-4,8,8);g.setColor(new Color(120,190,255));g.fillRect(l+84*m/size-4,t+232*m/size-4,8,8);g.setColor(new Color(160,220,190));g.fillRect(l+148*m/size-4,t+56*m/size-4,8,8);}g.setColor(Color.WHITE);g.fillOval(l+(int)(x*m/size)-4,t+(int)(z*m/size)-4,8,8);if(practice){g.setColor(new Color(100,240,150));g.fillRect(l+(int)(TRAIN_X*m/size)-6,t+(int)(TRAIN_Z*m/size)-6,12,12);}g.setColor(new Color(255,160,65));for(Block q:blocks.nearby(x,z,practice?42:35))if(Objects.equals(blocks.get(q),57)&&!marketProtected(q))g.fillRect(l+q.x()*m/size-2,t+q.z()*m/size-2,5,5);g.setColor(Color.WHITE);g.drawString(practice?"Yeşil: TEST | Turuncu: Sandık":"Altın: market | Turuncu: sandık",l,t+m+17);}
        int rem=Math.max(0,matchSeconds-(int)((System.nanoTime()-matchStart)/1_000_000_000L)); String tm=String.format("%02d:%02d",rem/60,rem%60); g.setColor(new Color(18,18,26,210)); g.fillRoundRect(w/2-72,18,144,30,10,10); g.setColor(Color.WHITE); g.drawString("Süre "+tm,w/2-32,39); if(achieveTicks>0){g.setColor(new Color(0,0,0,185));g.fillRoundRect(w/2-185,58,370,36,12,12);g.setColor(new Color(244,212,113));g.drawString(achieveText,w/2-170,82);}
        g.dispose();
    }
    void hudCentered(Graphics2D g,String text,int w,int y,int size){g.setFont(new Font("SansSerif",Font.BOLD,size));g.setColor(Color.WHITE);g.drawString(text,(w-g.getFontMetrics().stringWidth(text))/2,y);g.setFont(new Font("SansSerif",Font.BOLD,16));}
    void hotbar(Graphics2D g,int w,int h){
        int size=53,left=(w-size*8)/2,top=h-size-13;
        g.setFont(new Font("SansSerif",Font.BOLD,13));
        String name=names[active()];
        String extraLabel=(active()==BAZOOKA||active()==UZI)?"Mühimmat: "+(creative?"∞":stock[ROCKET]):active()==70?"Buz: "+(creative?"∞":iceCharges)+" / 3 | Yedek: "+stock[ROCKET]:"";
        int tw=g.getFontMetrics().stringWidth(name);
        int ew=g.getFontMetrics().stringWidth(extraLabel);
        g.setColor(new Color(0,0,0,150));g.fillRoundRect((w-Math.max(tw,ew))/2-9,top-43,Math.max(tw,ew)+18,39,7,7);
        g.setColor(Color.WHITE);g.drawString(name,(w-tw)/2,top-28);
        if(!extraLabel.isEmpty())g.drawString(extraLabel,(w-ew)/2,top-11);
        for(int i=0;i<8;i++){
            int a=left+i*size;
            g.setColor(new Color(25,30,35,210));g.fillRect(a,top,size,size);
            g.setColor(new Color(130,140,145));g.drawRect(a+2,top+2,size-4,size-4);
            item(g,a+size/2,top+19,29,slots[i]);
            g.setColor(Color.WHITE);g.drawString(""+(i+1),a+6,top+14);g.drawString(slots[i]==64?"":creative?"∞":""+stock[slots[i]],a+size-22,top+size-6);
            if(i==selected){g.setColor(Color.WHITE);g.setStroke(new BasicStroke(3));g.drawRect(a+1,top+1,size-2,size-2);g.setStroke(new BasicStroke(1));}
        }
    }
    boolean bladeFlying=false, bladeReturning=false; double bx,by,bz,bdx,bdy,bdz,bladeDistance; final Set<Mob> bladeHits=new HashSet<>(); final Set<String> bladePeers=new HashSet<>();
    void throwBlade(){if(skinId!=0||bladeFlying||cooldown>0||upgrade<1||!owned(SABER))return;bladeFlying=true;bladeReturning=false;bladeDistance=0;bladeHits.clear();bladePeers.clear();bdx=Math.sin(yaw)*Math.cos(pitch);bdy=-Math.sin(pitch);bdz=Math.cos(yaw)*Math.cos(pitch);bx=x+bdx*.6;by=y+eye()+bdy*.6;bz=z+bdz*.6;sound(5);}
    void updateBlade(){if(!bladeFlying)return;if(dead){bladeFlying=false;return;}if(bladeReturning){double a=x-bx,b=y+eye()-by,c=z-bz,d=Math.sqrt(a*a+b*b+c*c);if(d<.65){bladeFlying=false;cooldown=15;return;}bdx=a/d;bdy=b/d;bdz=c/d;}for(int i=0;i<4;i++){double a=bx+bdx*.14,b=by+bdy*.14,c=bz+bdz*.14;if(!bladeReturning&&inside(new Block((int)Math.floor(a),(int)Math.floor(b),(int)Math.floor(c)),a,b,c)){bladeReturning=true;break;}bx=a;by=b;bz=c;bladeDistance+=.14;for(Mob m:mobs)if(m.hp>0&&Math.hypot(m.x-bx,m.z-bz)<.65&&by>=m.y&&by<=m.y+1.82&&bladeHits.add(m))hitMob(m,scaled(26));if(net!=null)for(var q:net.peers.values())if(q.hp()>0&&Math.hypot(q.x()-bx,q.z()-bz)<.65&&by>=q.y()&&by<=q.y()+1.82&&bladePeers.add(q.id()))net.send("H|"+net.id+"|"+q.id()+"|"+scaled(26));}if(bladeDistance>=12)bladeReturning=true;}
    void drawBlade(Graphics2D g,int w,int h){if(!bladeFlying)return;Vec v=camera(bx,by,bz);if(v.z()<.15)return;double f=w*.68;Graphics2D t=(Graphics2D)g.create();int a=(int)(w/2+f*v.x()/v.z()),b=(int)(h/2-f*v.y()/v.z());t.translate(a,b);t.rotate(bladeDistance*2);item(t,0,0,(int)Math.max(12,Math.min(100,f/v.z())),SABER);t.dispose();}
    void drawSky(Graphics2D g,int w,int h){double f=w*.68;Vec moon=camera(-260,220,410);if(moon.z()>1){int a=(int)(w/2+f*moon.x()/moon.z()),b=(int)(h/2-f*moon.y()/moon.z()),r=(int)Math.min(100,Math.max(12,f*22/moon.z()));g.setColor(new Color(235,235,220,210));g.fillOval(a-r,b-r,r*2,r*2);}double drift=(System.nanoTime()/1e9)%240*.35;for(int i=0;i<18;i++){double angle=i*2*Math.PI/18;Vec v=camera(50+Math.sin(angle)*180+drift,38+(i%3)*8,50+Math.cos(angle)*180);if(v.z()<10)continue;int a=(int)(w/2+f*v.x()/v.z()),b=(int)(h/2-f*v.y()/v.z()),r=(int)Math.min(180,f*24/v.z());g.setColor(new Color(190,195,215,40));g.fillOval(a-r,b-r/4,2*r,r/2);g.fillOval(a-r/2,b-r/2,r,r/2);}}
    java.awt.image.BufferedImage overview;
    java.awt.image.BufferedImage mapImage(){if(overview!=null)return overview; int n=practice?42:villageSize; overview=new java.awt.image.BufferedImage(n*3,n*3,java.awt.image.BufferedImage.TYPE_INT_RGB); Graphics2D g=overview.createGraphics();g.setColor(new Color(16,19,32));g.fillRect(0,0,n*3,n*3);for(int a=0;a<n;a++)for(int c=0;c<n;c++)for(int b=18;b>=-4;b--){Integer t=blocks.get(new Block(a,b,c));if(t!=null){g.setColor(shade(palette[t],b>0?1.15:.85));g.fillRect(a*3,c*3,3,3);break;}}g.setColor(new Color(100,213,244));if(!practice)for(int[] q:new int[][]{{150,158},{228,94},{84,222},{58,140}}){g.fillOval(q[0]*3-9,q[1]*3-9,18,18);}g.setColor(new Color(255,202,88));for(int[] q:markets())g.fillRect(q[0]*3-7,q[1]*3-7,14,14);g.dispose();return overview;}
    void welcome(Graphics2D g,int w,int h){
        float alpha=(float)Math.min(1,Math.min((160-intro)/24.0,intro/26.0));
        g.setColor(new Color(0,0,0,100));g.fillRect(0,0,w,48);g.fillRect(0,h-48,w,48);
        Graphics2D t=(Graphics2D)g.create();t.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        t.setComposite(AlphaComposite.SrcOver.derive(Math.max(0,alpha)));
        String font="Serif";for(String n:GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())if(n.equalsIgnoreCase("Old English Text MT"))font=n;
        t.setFont(new Font(font,Font.BOLD,Math.min(74,w/12)));String title="SKYhic'e";
        java.awt.Shape glyph=t.getFont().createGlyphVector(t.getFontRenderContext(),title).getOutline((w-t.getFontMetrics().stringWidth(title))/2f,h/2f-10);
        t.setColor(new Color(24,13,24));t.setStroke(new BasicStroke(7));t.draw(glyph);t.setPaint(new GradientPaint(0,h/2-80,new Color(255,239,188),0,h/2,new Color(160,111,54)));t.fill(glyph);
        centered(t,"HOŞ GELDİNİZ",h/2+38,30,new Color(239,216,166));t.setColor(new Color(191,146,76));t.drawLine(w/2-145,h/2+54,w/2+145,h/2+54);t.dispose();
    }
    // First-person body: no head geometry, so the camera never clips through its own face.
    void firstPersonBody(java.util.List<Face> faces){
        if(pitch<.48 || dead)return;
        Mob m=new Mob(x-Math.sin(yaw)*.30,y,z-Math.cos(yaw)*.30,0);m.angle=yaw;
        Color coat=ArenaNet.coat(skinId), trim=skinId==1?new Color(93,221,255):skinId==2?new Color(161,103,189):new Color(205,183,115);
        double e=eye(), scale=e/1.6;
        mobBox(m,faces,-.19,.76*scale,-.18,.38,.42*scale,.30,coat);
        mobBox(m,faces,-.15,.85*scale,.12,.30,.07*scale,.025,trim);
        if(skinId==2)mobBox(m,faces,-.23,.52*scale,-.18,.46,.35*scale,.36,new Color(84,49,98));
        boolean moving=key(KeyEvent.VK_W)||key(KeyEvent.VK_S)||key(KeyEvent.VK_A)||key(KeyEvent.VK_D);
        for(int k=0;k<2;k++){
            double a=k==0?-.18:.02;
            double stride=moving?Math.sin(walkPhase)*(k==0?.15:-.15):0;
            double lift=grounded?0:.10;
            mobBox(m,faces,a,.13*scale+lift, .12+stride,.16,.63*scale-lift,.20,shade(coat,.78));
            mobBox(m,faces,a,.02*scale+lift, .19+stride,.16,.12*scale,.36,shade(coat,.55));
        }
    }
    void drawOwnBody(Graphics2D g,int w,int h){
        if(pitch<.48||dead)return;
        double oldX=camX,oldY=camY,oldZ=camZ;camX=x;camY=y+eye();camZ=z;
        java.util.List<Face> bodyFaces=new ArrayList<>();firstPersonBody(bodyFaces);
        bodyFaces.sort(Comparator.comparingDouble(Face::depth).reversed());
        double focal=Math.min(w*.68,h*.95);
        for(Face f:bodyFaces){java.util.List<Vec> vs=clip(f.v());if(vs.size()<3)continue;Polygon p=new Polygon();for(Vec v:vs)p.addPoint((int)(w/2.0+focal*v.x()/v.z()),(int)(h/2.0-focal*v.y()/v.z()));g.setColor(f.color());g.fillPolygon(p);g.setColor(shade(f.color(),.62));g.drawPolygon(p);}
        camX=oldX;camY=oldY;camZ=oldZ;
    }
    protected void paintComponent(Graphics gg){
        super.paintComponent(gg);Graphics2D g=(Graphics2D)gg.create();int w=getWidth(),h=getHeight();
        if(intro>160){g.setColor(new Color(17,18,30));g.fillRect(0,0,w,h);int n=Math.min(h-150,w-100);g.drawImage(mapImage(),(w-n)/2,65,n,n,null);centered(g,"SKYhic | ARENA HARİTASI",44,Math.max(28,h/26),Color.WHITE);centered(g,"Mavi: Tünel girişleri   Altın: Marketler",h-35,Math.max(22,h/38),Color.WHITE);g.dispose();return;} g.setPaint(new GradientPaint(0,0,new Color(18,18,30),0,h,new Color(44,48,66)));g.fillRect(0,0,w,h);setupCamera();rendering=true;drawSky(g,w,h);
        java.util.List<Face> faces=new ArrayList<>();Hit hit=ray();
        for(Block b:blocks.nearby(x,z,32)){
            if(Math.abs(b.x()-x)>32||Math.abs(b.z()-z)>32||Math.abs(b.y()-y)>24)continue;
            if(b.y()<0 && y>=1 && blocks.containsKey(new Block(b.x(),b.y()+1,b.z())) && blocks.containsKey(new Block(b.x()+1,b.y(),b.z())) && blocks.containsKey(new Block(b.x()-1,b.y(),b.z())) && blocks.containsKey(new Block(b.x(),b.y(),b.z()+1)) && blocks.containsKey(new Block(b.x(),b.y(),b.z()-1)))continue; Vec center=camera(b.x()+.5,b.y()+.5,b.z()+.5);if(center.z() < -1.5 || Math.abs(center.x())>Math.max(0,center.z())*1.1+2)continue;
            int type=blocks.get(b);
            for(Shape q:shapes(b))for(int i=0;i<6;i++){
                int[] d=dirs[i];Block neighbor=new Block(b.x()+d[0],b.y()+d[1],b.z()+d[2]);Integer nt=blocks.get(neighbor);
                if(type!=5&&type!=6&&type!=7&&type!=57&&nt!=null&&nt!=5&&nt!=6&&nt!=7&&nt!=57)continue;
                double cx=b.x()+q.x()+q.w()/2,cy=b.y()+q.y()+q.h()/2,cz=b.z()+q.z()+q.d()/2;
                if((camX-cx)*d[0]+(camY-cy)*d[1]+(camZ-cz)*d[2]<=Math.abs(d[0])*q.w()/2+Math.abs(d[1])*q.h()/2+Math.abs(d[2])*q.d()/2)continue;
                Vec[] v=new Vec[4];double depth=0;
                for(int j=0;j<4;j++){int[] c=corners[i][j];v[j]=camera(b.x()+q.x()+c[0]*q.w(),b.y()+q.y()+c[1]*q.h(),b.z()+q.z()+c[2]*q.d());depth+=v[j].z();}
                Color color=shade(palette[type],lighting[i]);if(type==6)color=new Color(color.getRed(),color.getGreen(),color.getBlue(),75);
                faces.add(new Face(v,hit!=null&&b.equals(hit.block())?shade(color,1.15):color,depth/4));
            }
        }
        for(Block b:blocks.nearby(x,z,22)){if(!Objects.equals(blocks.get(b),57)||Math.hypot(b.x()+.5-x,b.z()+.5-z)>22)continue;Mob chest=new Mob(b.x()+.5,b.y(),b.z()+.5,0);Color brass=new Color(226,179,72),iron=new Color(75,49,34);mobBox(chest,faces,-.425,.59,-.425,.85,.055,.85,iron);for(double side:new double[]{-.433,.415}){mobBox(chest,faces,-.085,.43,side,.17,.18,.018,brass);mobBox(chest,faces,side,.43,-.085,.018,.18,.17,brass);}}
        merchantFaces(faces);mobFaces(faces);if(net!=null)net.draw(this,faces);if(thirdPerson&&intro==0&&Math.hypot(camX-x,camZ-z)>.65)ArenaNet.hero(this,faces,x,y,z,yaw,skinId,climbTick>0,walkPhase,!grounded);faces.sort(Comparator.comparingDouble(Face::depth).reversed());double focal=w*.68;
        for(Face f:faces){java.util.List<Vec> vs=clip(f.v());if(vs.size()<3)continue;Polygon p=new Polygon();for(Vec v:vs)p.addPoint((int)(w/2.0+focal*v.x()/v.z()),(int)(h/2.0-focal*v.y()/v.z()));g.setColor(f.color());g.fillPolygon(p);g.setColor(f.color().getAlpha()<255?new Color(200,245,255,220):shade(f.color(),.62));if(f.depth()<14)g.drawPolygon(p);}
        if(intro>0){welcome(g,w,h);rendering=false;g.dispose();return;}
        effects(g,w,h);drawBlade(g,w,h);g.setPaint(new GradientPaint(0,0,new Color(18,14,24,0),0,h,new Color(8,8,12,85)));g.fillRect(0,0,w,h);g.setColor(new Color(0,0,0,70));g.fillRect(0,0,80,h);g.fillRect(w-80,0,80,h);drawDrops(g,w,h);
        if(intro==0&&(!thirdPerson||Math.hypot(camX-x,camZ-z)<=.65)){drawOwnBody(g,w,h);hand(g,w,h);}
        if(mining!=null&&breakTicks>0){int a=w/2-42,b=h/2+20;g.setColor(new Color(0,0,0,165));g.fillRect(a,b,84,7);g.setColor(Color.WHITE);g.fillRect(a+1,b+1,82*breakTicks/(Objects.equals(blocks.get(mining),57)?35:95),5);g.setColor(new Color(30,30,30,180));Vec v=camera(mining.x()+.5,mining.y()+.5,mining.z()+.5);if(v.z()>.1){int cx=(int)(w/2+focal*v.x()/v.z()),cy=(int)(h/2-focal*v.y()/v.z());int n=Math.min(65,(int)(focal/v.z()/3));for(int i=0;i<breakTicks/7;i++){double angle=i*2.4;g.drawLine(cx,cy,cx+(int)(Math.cos(angle)*n),cy+(int)(Math.sin(angle)*n));}}}
        if(damageFlash>0){g.setColor(new Color(220,20,30,damageFlash*4));g.fillRect(0,0,w,h);}
        if(creative&&intro==0)hotbar(g,w,h);if(intro==0)healthHUD(g,w,h);
        g.setColor(Color.WHITE);g.setStroke(new BasicStroke(2));int ax=w/2,ay=h/2;if(thirdPerson){Vec aim=camera(x+Math.sin(yaw)*Math.cos(pitch)*8,y+eye()-Math.sin(pitch)*8,z+Math.cos(yaw)*Math.cos(pitch)*8);if(aim.z()>.1){ax=(int)(w/2+w*.68*aim.x()/aim.z());ay=(int)(h/2-w*.68*aim.y()/aim.z());}}g.drawLine(ax-8,ay,ax+8,ay);g.drawLine(ax,ay-8,ax,ay+8);
        if(flash>0){g.setColor(new Color(255,225,150,Math.min(150,flash*3)));g.fillRect(0,0,w,h);}
        g.setFont(new Font("SansSerif",Font.BOLD,15));g.setColor(Color.WHITE);g.drawString(skinNames[skinId]+"  |  "+names[active()],w/2-130,25);
        if(intro>0){centered(g,"S K Y h i c",h/2,56,new Color(240,222,177));centered(g,"GÖKYÜZÜNDEKİ ARENA",h/2+42,18,Color.WHITE);}
        if(practice&&Math.hypot(x-7.5,z-21.5)<24){Vec sign=camera(7.5,4.2,21.5);if(sign.z()>.2){int sx=(int)(w/2+w*.68*sign.x()/sign.z()),sy=(int)(h/2-w*.68*sign.y()/sign.z());g.setFont(new Font("SansSerif",Font.BOLD,24));g.setColor(new Color(12,20,18,230));g.fillRoundRect(sx-95,sy-25,190,34,8,8);g.setColor(new Color(120,255,170));g.drawString("TEST ODASI",sx-76,sy);}}trainingLabel(g,w,h);lootLabels(g,w,h);mobHUD(g);marketLabels(g,w,h);drawChat(g,w,h);drawTab(g,w,h);if(abilityBought){g.setColor(new Color(140,220,255));g.drawString((skinId==1?"BUZ ELDİVENİ  ":"")+"F: "+(abilityWait==0?"HAZIR":(abilityWait+62)/63+" sn"),24,h-160);}if(stunned>0)centered(g,"SERSEMLEDİN",h/2-50,25,new Color(130,220,255));if(iceVisual>0){g.setColor(new Color(130,220,255,130));for(int i=0;i<18;i++){double a=i*2.4;int r=(24-iceVisual)*8;g.fillRect(w/2+(int)(Math.cos(a)*r),h/2+(int)(Math.sin(a)*r),5,7);}}if(inventory)inventoryPanel(g,w,h);
        if(dead||paused)overlay(g,w,h);
        if(!grounded&&intro==0&&!dead){int a=(int)Math.min(70,Math.abs(vy)*220); g.setColor(new Color(210,220,255,a/3)); g.drawOval(w/2-18,h/2-18,36,36);}
        if(deathAnim>0){g.setColor(new Color(130,0,0,Math.min(150,deathAnim*2))); g.fillRect(0,0,w,h); centered(g,"YIKILIYORSUN",h/2-8,deathAnim>45?34:26,new Color(255,215,215));}
        rendering=false;g.dispose();
    }
    final java.util.List<String> messages=new ArrayList<>();

    void drawTab(Graphics2D g,int w,int h){
        if(!showTab)return;
        g.setColor(new Color(5,6,10,210));g.fillRoundRect(w/2-180,70,360,180,16,16);
        g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,18));g.drawString("SUNUCU OYUNCULARI",w/2-88,95);
        g.setFont(new Font("SansSerif",Font.PLAIN,14));int y0=122;g.drawString(playerName+"  |  Kill: "+kills+"  |  Can: "+health,w/2-155,y0); y0+=22;
        if(net!=null) for(var p:net.peers.values()){g.drawString(p.name()+"  |  Can: "+p.hp(),w/2-155,y0); y0+=20;}
    }
    boolean chatOpen=false,skipChatChar=false;String chatText="";void closeChat(){chatOpen=false;keys.clear();captureMouse();}
    void chat(String msg){messages.add(msg);if(messages.size()>60)messages.remove(0);}
    void drawChat(Graphics2D g,int w,int h){g.setFont(new Font("SansSerif",Font.PLAIN,Math.max(17,h/48)));int yy=h-125;for(int i=messages.size()-1;i>=Math.max(0,messages.size()-5);i--){String m=messages.get(i);while(g.getFontMetrics().stringWidth(m)>w/2&&m.length()>4)m=m.substring(0,m.length()-4);g.setColor(new Color(0,0,0,135));g.fillRect(10,yy-15,g.getFontMetrics().stringWidth(m)+12,19);g.setColor(Color.WHITE);g.drawString(m,16,yy);yy-=22;}if(chatOpen){g.setColor(new Color(0,0,0,220));g.fillRect(8,h-44,w-16,34);g.setColor(Color.WHITE);g.drawString("> "+chatText+"_",18,h-22);}}
    static final java.nio.file.Path DIR=java.nio.file.Path.of(System.getProperty("user.home"),".skyblock-worlds");
    java.nio.file.Path worldFile; String worldName=""; JFrame frame;
    static final int[] baseKeys={KeyEvent.VK_W,KeyEvent.VK_A,KeyEvent.VK_S,KeyEvent.VK_D,KeyEvent.VK_SPACE,KeyEvent.VK_CONTROL,KeyEvent.VK_E,KeyEvent.VK_T};
    static final int[] userKeys=baseKeys.clone();
    static int mapped(int k){for(int i=0;i<userKeys.length;i++)if(userKeys[i]==k)return baseKeys[i];for(int i=0;i<baseKeys.length;i++)if(baseKeys[i]==k&&userKeys[i]!=k)return -1;return k;}
    static void controls(JFrame f){String[] labels={"İleri","Sol","Geri","Sağ","Zıpla","Çömel","Envanter","Sohbet"};JPanel panel=new JPanel(new GridLayout(0,2,8,8));for(int i=0;i<labels.length;i++){final int q=i;JButton b=new JButton(KeyEvent.getKeyText(userKeys[i]));panel.add(new JLabel(labels[i]));panel.add(b);b.addActionListener(e->{JTextField input=new JTextField(12);input.setText("Tuşa bas");input.addKeyListener(new KeyAdapter(){public void keyPressed(KeyEvent ev){int k=ev.getKeyCode();for(int j=0;j<userKeys.length;j++)if(j!=q&&userKeys[j]==k)return;userKeys[q]=k;b.setText(KeyEvent.getKeyText(k));input.setText(KeyEvent.getKeyText(k));ev.consume();}});JOptionPane.showMessageDialog(f,input,"Yeni tuş",JOptionPane.PLAIN_MESSAGE);});}String[] sizes={"960×640","1280×720","1600×900","1920×1080","Tam ekran"};JComboBox<String> box=new JComboBox<>(sizes);panel.add(new JLabel("Çözünürlük"));panel.add(box);if(JOptionPane.showConfirmDialog(f,panel,"Görüntü ve tuş ayarları",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){int i=box.getSelectedIndex();if(i==4)f.setExtendedState(JFrame.MAXIMIZED_BOTH);else {f.setExtendedState(JFrame.NORMAL);int[][] sz={{960,640},{1280,720},{1600,900},{1920,1080}};f.setSize(sz[i][0],sz[i][1]);}}}
    static double defaultSensitivity=.0035; static boolean defaultCreative=false; static String accountName=""; static int guestCounter=1;
    boolean saveWorld(){if(worldFile==null)return true;try{java.nio.file.Files.createDirectories(DIR);java.nio.file.Path tmp=worldFile.resolveSibling(worldFile.getFileName()+".tmp");try(var o=new java.io.DataOutputStream(java.nio.file.Files.newOutputStream(tmp))){o.writeUTF("SKY24");o.writeUTF(worldName);o.writeBoolean(creative);o.writeDouble(sensitivity);o.writeInt(blocks.size());for(var e:blocks.entrySet()){Block b=e.getKey();o.writeInt(b.x());o.writeInt(b.y());o.writeInt(b.z());o.writeInt(e.getValue());o.writeBoolean(openDoors.contains(b));}o.writeDouble(x);o.writeDouble(y);o.writeDouble(z);o.writeDouble(yaw);o.writeDouble(pitch);o.writeInt(health);o.writeBoolean(dead);o.writeBoolean(flying);o.writeInt(deaths);o.writeInt(destroyed);o.writeInt(shots);o.writeInt(selected);for(int n:slots)o.writeInt(n);o.writeDouble(0);o.writeDouble(0);o.writeDouble(0);o.writeInt(0);o.writeInt(messages.size());for(String m:messages)o.writeUTF(m);o.writeBoolean(village);for(int n:stock)o.writeInt(n);o.writeInt(modelId);o.writeInt(drops.size());for(Drop d:drops){o.writeInt(d.type());o.writeDouble(d.x());o.writeDouble(d.y());o.writeDouble(d.z());}o.writeInt(villageSize);o.writeBoolean(regenerate);o.writeInt(mobs.size());for(Mob m:mobs){o.writeDouble(m.x);o.writeDouble(m.y);o.writeDouble(m.z);o.writeInt(m.hp);o.writeInt(m.model);o.writeDouble(m.vy);o.writeDouble(m.peak);o.writeDouble(m.angle);}o.writeUTF(playerName);o.writeInt(iceCharges);}java.nio.file.Files.move(tmp,worldFile,java.nio.file.StandardCopyOption.REPLACE_EXISTING);return true;}catch(Exception ex){JOptionPane.showMessageDialog(this,"Kayıt başarısız: "+ex.getMessage());return false;}}
    void loadWorld(java.nio.file.Path file)throws Exception{try(var in=new java.io.DataInputStream(java.nio.file.Files.newInputStream(file))){String version=in.readUTF();if(!version.equals("SKY11")&&!version.equals("SKY12")&&!version.equals("SKY13")&&!version.equals("SKY14")&&!version.equals("SKY15")&&!version.equals("SKY16")&&!version.equals("SKY17")&&!version.equals("SKY18")&&!version.equals("SKY19")&&!version.equals("SKY22")&&!version.equals("SKY23")&&!version.equals("SKY24"))throw new java.io.IOException("Bilinmeyen kayıt");worldName=in.readUTF();creative=in.readBoolean();sensitivity=in.readDouble();blocks.clear();openDoors.clear();int n=in.readInt();if(n<0||n>2000000)throw new java.io.IOException("Geçersiz blok sayısı");for(int i=0;i<n;i++){Block b=new Block(in.readInt(),in.readInt(),in.readInt());int t=in.readInt();if(t<0||t>=60)throw new java.io.IOException("Geçersiz blok");blocks.put(b,t);if(in.readBoolean())openDoors.add(b);}x=in.readDouble();y=in.readDouble();z=in.readDouble();yaw=in.readDouble();pitch=in.readDouble();health=in.readInt();dead=in.readBoolean();flying=in.readBoolean();deaths=in.readInt();destroyed=in.readInt();shots=in.readInt();selected=in.readInt();for(int i=0;i<8;i++)slots[i]=in.readInt();double oldX=in.readDouble(),oldY=in.readDouble(),oldZ=in.readDouble();int oldHp=in.readInt();messages.clear();int count=in.readInt();for(int i=0;i<count;i++)messages.add(in.readUTF());village=!version.equals("SKY11")&&in.readBoolean();if(version.equals("SKY13")||version.equals("SKY14")||version.equals("SKY15")||version.equals("SKY16")||version.equals("SKY17")||(version.equals("SKY18")||version.equals("SKY19")||version.equals("SKY22")||version.equals("SKY23")||version.equals("SKY24"))){int stockCount=(version.equals("SKY23")||version.equals("SKY24"))?stock.length:version.equals("SKY19")?78:(version.equals("SKY17")||version.equals("SKY18"))?77:76; for(int i=0;i<stockCount;i++)stock[i]=in.readInt(); if(stockCount<stock.length)for(int i=stockCount;i<stock.length;i++)stock[i]=0;modelId=in.readInt();int dc=in.readInt();for(int i=0;i<dc;i++)drops.add(new Drop(in.readInt(),in.readDouble(),in.readDouble(),in.readDouble(),0,30));}else{for(int t:slots)if(t!=64)stock[t]=64;}villageSize=(version.equals("SKY14")||version.equals("SKY15")||version.equals("SKY16")||version.equals("SKY17")||(version.equals("SKY18")||version.equals("SKY19")||version.equals("SKY22")||version.equals("SKY23")||version.equals("SKY24")))?in.readInt():35;regenerate=(version.equals("SKY14")||version.equals("SKY15")||version.equals("SKY16")||version.equals("SKY17")||(version.equals("SKY18")||version.equals("SKY19")||version.equals("SKY22")||version.equals("SKY23")||version.equals("SKY24")))&&in.readBoolean();mobs.clear();if(version.equals("SKY16")||version.equals("SKY17")||(version.equals("SKY18")||version.equals("SKY19")||version.equals("SKY22")||version.equals("SKY23")||version.equals("SKY24"))){int mc=in.readInt();if(mc<0||mc>20)throw new java.io.IOException("Geçersiz mob sayısı");for(int i=0;i<mc;i++){Mob m=new Mob(in.readDouble(),in.readDouble(),in.readDouble(),0);m.hp=in.readInt();m.model=in.readInt();m.vy=in.readDouble();m.peak=in.readDouble();m.angle=in.readDouble();if(m.hp>0)mobs.add(m);}}else if(oldHp>0){Mob m=new Mob(oldX,oldY,oldZ,modelId);m.hp=oldHp;mobs.add(m);}if((version.equals("SKY18")||version.equals("SKY19")||version.equals("SKY22")||version.equals("SKY23")||version.equals("SKY24"))){playerName=in.readUTF();iceCharges=in.readInt();}for(int i=0;i<8;i++)if(removed(slots[i]))slots[i]=EMPTY;for(int i=0;i<stock.length;i++)if(removed(i))stock[i]=0;drops.removeIf(d->removed(d.type()));fallPeak=y;grounded=collides(x,y-.08,z);worldFile=file;}}
    void returnHome(){if(!saveWorld())return;if(marketDialog!=null)marketDialog.dispose();if(net!=null){net.close();net=null;}paused=true;releaseMouse();for(ActionListener a:gameTimer.getActionListeners())gameTimer.removeActionListener(a);gameTimer.stop();audio.shutdownNow();home(frame);}
    static String label(java.nio.file.Path p){try(var in=new java.io.DataInputStream(java.nio.file.Files.newInputStream(p))){in.readUTF();return in.readUTF();}catch(Exception e){return p.getFileName().toString();}}
    static JButton menu(String text){JButton b=new JButton(text);b.setFont(new Font("Serif",Font.BOLD,25));b.setForeground(new Color(232,215,180));b.setBackground(new Color(48,39,55));return b;}
    static java.util.prefs.Preferences achievementPrefs(){return java.util.prefs.Preferences.userRoot().node("skyhic/achievements/"+Integer.toHexString(accountName.hashCode()));}
    static void unlock(String a){unlockedAchievements.add(a);achievementPrefs().putBoolean(a.substring(0,a.indexOf(" — ")),true);}
    static void achievements(JFrame f){java.util.List<String> base=java.util.List.of("Macera Zamanı — 3 kişiyi aynı anda dondur.","İlk Kan — İlk rakibini indir.","Pazar Ustası — Marketten ilk eşyanı al.");DefaultListModel<String> model=new DefaultListModel<>();for(String a:base)model.addElement((achievementPrefs().getBoolean(a.substring(0,a.indexOf(" — ")),false)?"✓ ":"• ")+a);JList<String> list=new JList<>(model);list.setVisibleRowCount(6);JScrollPane sp=new JScrollPane(list);sp.setPreferredSize(new Dimension(420,160));JOptionPane.showMessageDialog(f,sp,"Başarımlar",JOptionPane.PLAIN_MESSAGE);} 
    static java.util.prefs.Preferences profilePrefs(){return java.util.prefs.Preferences.userRoot().node("skyhic/profiles");}
    static java.util.List<String> profiles(){java.util.List<String> names=new ArrayList<>();try{for(String key:profilePrefs().keys())if(key.startsWith("p_"))names.add(profilePrefs().get(key,""));}catch(Exception ignored){}names.removeIf(String::isBlank);names.sort(String.CASE_INSENSITIVE_ORDER);return names;}
    static void selectProfile(String name,boolean remember){accountName=name;profilePrefs().put("p_"+java.util.UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)),name);profilePrefs().put("last",remember?name:"");try{profilePrefs().flush();}catch(Exception ignored){}}
    static boolean accountDialog(JFrame f){
        java.util.List<String> saved=profiles();JComboBox<String> list=new JComboBox<>(saved.toArray(new String[0]));list.setSelectedItem(accountName);JTextField fresh=new JTextField(20);JCheckBox remember=new JCheckBox("Hesabımı hatırla",true);
        JPanel panel=new JPanel(new GridLayout(0,1,6,6));panel.add(new JLabel("Kayıtlı hesaplar"));panel.add(list);panel.add(new JLabel("Yeni hesap adı"));panel.add(fresh);panel.add(remember);
        int choice=JOptionPane.showOptionDialog(f,panel,"SKYhic | Hesaplar",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,new String[]{"Giriş yap","Hesap ekle","Geri"},null);
        String name=choice==0?(String)list.getSelectedItem():choice==1?fresh.getText().trim():null;
        if(name==null||name.isBlank())return false;if(name.length()>32){JOptionPane.showMessageDialog(f,"Hesap adı en fazla 32 karakter olabilir.");return false;}
        selectProfile(name,remember.isSelected());return true;
    }
    static void home(JFrame f){JPanel root=new JPanel(new BorderLayout(18,18));root.setBackground(new Color(19,17,29));root.setBorder(BorderFactory.createEmptyBorder(34,90,34,90));JLabel title=new JLabel("S K Y h i c  V20",SwingConstants.CENTER);title.setFont(new Font("Serif",Font.BOLD,80));title.setForeground(new Color(230,207,159));root.add(title,BorderLayout.NORTH);JPanel top=new JPanel(new GridLayout(2,1));top.setOpaque(false);top.add(title);JLabel acc=new JLabel((accountName==null||accountName.isBlank()?"Hesap: Oyuncu":"Hesap: "+accountName),SwingConstants.CENTER);acc.setForeground(new Color(196,196,210));top.add(acc);root.add(top,BorderLayout.NORTH);JPanel buttons=new JPanel(new GridLayout(6,1,12,12));buttons.setOpaque(false);for(String v:new String[]{"OYNA","ALIŞTIRMA","BAŞARIMLAR","HESAPLAR","AYARLAR","ÇIKIŞ"}){JButton b=menu(v);buttons.add(b);b.addActionListener(e->{try{switch(v){case "OYNA"->online(f);case "ALIŞTIRMA"->choose(f,null,true);case "BAŞARIMLAR"->achievements(f);case "HESAPLAR"->{if(accountDialog(f))home(f);} case "AYARLAR"->controls(f); default->f.dispose();}}catch(Exception ex){JOptionPane.showMessageDialog(f,ex.getMessage());}});}root.add(buttons);f.setContentPane(root);f.revalidate();f.repaint();}
    static void choose(JFrame f,ArenaNet net,boolean practice){JPanel root=new JPanel(new BorderLayout(15,15));root.setBackground(new Color(20,18,30));root.setBorder(BorderFactory.createEmptyBorder(24,20,24,20));String defaultNick=accountName!=null&&!accountName.isBlank()?accountName:"Oyuncu";JTextField nick=new JTextField(defaultNick);JLabel title=new JLabel("ŞAMPİYONUNU SEÇ",SwingConstants.CENTER);title.setForeground(new Color(231,203,151));title.setFont(new Font("Serif",Font.BOLD,35));JPanel head=new JPanel(new GridLayout(2,1));head.setOpaque(false);head.add(title);head.add(nick);root.add(head,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout(14,14));center.setOpaque(false);
        String[] names={"Şövalye","Kara Buz Kralı","Bataklık Cadısı","Bazukaman"};String[] desc={"Kılıç ustası - 24 hasar\nYakın dövüş baskısı","Lacivert gotik buz büyücüsü\nAsa - 18 hasar - kontrol","Can çeken dikenli gül\n15 hasar + kendini iyileştirme","Biraz deli, zincirli zırhlı ağır topçu\n5 roket · 40 hasar · kırbaç 22"};
        final int[] selectedHero={0}; JTextArea info=new JTextArea(desc[0]); info.setEditable(false); info.setFont(new Font("SansSerif",Font.BOLD,16)); info.setForeground(Color.WHITE); info.setBackground(new Color(17,17,25)); info.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(110,95,135)),BorderFactory.createEmptyBorder(12,12,12,12)));
        JPanel preview=new JPanel(){protected void paintComponent(Graphics gg){super.paintComponent(gg);Graphics2D g=(Graphics2D)gg;g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setPaint(new GradientPaint(0,0,new Color(26,23,34),0,getHeight(),new Color(16,16,24)));g.fillRoundRect(0,0,getWidth(),getHeight(),18,18);g.setColor(new Color(255,255,255,25));g.fillOval(getWidth()-120,25,60,60);int n=selectedHero[0];Color coat=ArenaNet.coat(n), head=ArenaNet.head(n); if(n==3) coat=new Color(96,58,43); if(n==1){coat=new Color(20,28,74); head=new Color(12,19,40);} int x=getWidth()/2-35,y=40; g.setColor(head);g.fillRect(x+10,y,50,46); g.setColor(coat);g.fillRect(x+6,y+48,58,66); g.fillRect(x-12,y+52,18,58); g.fillRect(x+64,y+52,18,58); g.fillRect(x+14,y+114,18,62); g.fillRect(x+42,y+114,18,62); g.setColor(new Color(235,235,245));g.fillRect(x+20,y+18,10,5);g.fillRect(x+40,y+18,10,5); if(n==0){g.setColor(new Color(226,198,96));g.fillRect(x+28,y+60,6,34);g.fillRect(x+18,y+72,26,6);} if(n==1){g.setColor(new Color(113,219,255));g.fillRect(x+30,y+60,6,48);g.fillRect(x+20,y+48,26,18);} if(n==2){g.setColor(new Color(178,57,93));g.fillOval(x+18,y+55,28,28);g.setColor(new Color(110,188,87));g.fillRect(x+30,y+82,6,36);g.setColor(new Color(84,49,98));g.fillPolygon(new int[]{x+6,x+64,x+51,x+18},new int[]{y+48,y+48,y+118,y+118},4);g.setColor(new Color(214,112,154));g.fillRect(x+19,y+30,6,3);g.fillRect(x+45,y+30,6,3);} if(n==3){g.setColor(new Color(62,62,68));g.fillRect(x+10,y+60,62,18);g.fillRect(x+60,y+64,18,10);} for(int r=0;r<5;r++){g.setColor(coat.brighter());g.fillRect(x+9,y+51+r*12,6,3);g.fillRect(x+57,y+51+r*12,5,3);g.setColor(coat.darker());g.fillRect(x+17,y+56+r*12,40,2);}if(n==1){g.setColor(new Color(103,198,248));for(int k=0;k<5;k++)g.fillRect(x+10+k*10,y-8-(k%2)*8,7,18);g.fillRect(x+15,y+24,12,4);g.fillRect(x+43,y+24,12,4);}if(n==3){g.setColor(new Color(220,173,128));g.fillRect(x+17,y+8,36,33);g.setColor(new Color(80,29,28));g.fillRect(x+20,y+30,29,8);g.setColor(Color.WHITE);for(int k=0;k<5;k++)g.fillRect(x+22+k*5,y+30,3,4);g.setColor(new Color(42,39,39));g.fillRect(x+20,y+12,12,7);g.fillRect(x+42,y+15,9,5);}if(n==2){g.setColor(new Color(70,35,78));g.fillRect(x-2,y-3,74,11);g.fillRect(x+12,y-26,46,24);g.fillRect(x+6,y+2,14,28);g.fillRect(x+50,y+2,14,28);g.setColor(new Color(142,86,175));g.fillRect(x+18,y-8,34,5);g.setColor(new Color(242,215,228));g.fillRect(x+23,y+20,5,3);g.fillRect(x+41,y+20,5,3);}if(n==0){g.setColor(new Color(49,54,66));g.fillRect(x+13,y+17,44,8);g.setColor(new Color(211,218,230));g.fillRect(x+32,y+6,5,35);}g.setColor(new Color(240,215,176));g.setFont(new Font("Serif",Font.BOLD,18));String nm=names[n];g.drawString(nm,(getWidth()-g.getFontMetrics().stringWidth(nm))/2,getHeight()-20);} }; preview.setPreferredSize(new Dimension(250,290));
        JPanel left=new JPanel(new BorderLayout(8,8));left.setOpaque(false);left.add(preview,BorderLayout.CENTER);left.add(info,BorderLayout.SOUTH); center.add(left,BorderLayout.WEST);
        JPanel cards=new JPanel(new GridLayout(2,2,12,12));cards.setOpaque(false); for(int i=0;i<4;i++){final int n=i; JButton card=menu("<html><center><b>"+names[i]+"</b><br><br>ÖNİZLE</center></html>"); card.setBackground(ArenaNet.coat(i)); card.addActionListener(e->{selectedHero[0]=n; info.setText(desc[n]); preview.repaint();}); cards.add(card);} center.add(cards,BorderLayout.CENTER); root.add(center,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new GridLayout(1,3,12,12));bottom.setOpaque(false); JButton start=menu("SEÇİLİ ŞAMPİYONLA BAŞLA"); JButton login=menu("Hesap girişi"); JButton achieves=menu("Başarımlar"); bottom.add(login);bottom.add(achieves);bottom.add(start); login.addActionListener(e->{if(accountDialog(f))nick.setText(accountName);}); achieves.addActionListener(e->{achievements(f);}); start.addActionListener(e->{SkyBlock g=new SkyBlock();g.practice=practice;g.net=net;g.skinId=selectedHero[0];g.playerName=nick.getText().isBlank()?"Oyuncu":nick.getText().trim();g.village=!practice;g.creative=practice;g.sensitivity=defaultSensitivity; if(g.village){g.generateVillage();g.randomVillageSpawn();} else {g.generatePracticeArena();} g.loadout();g.resetVitals();g.frame=f;f.setContentPane(g);f.revalidate();g.requestFocusInWindow();if(g.village)g.beginIntro();else g.captureMouse();});
        root.add(bottom,BorderLayout.SOUTH);f.setContentPane(root);f.revalidate();}
    static void online(JFrame f)throws Exception{JPanel p=new JPanel(new BorderLayout(8,8));DefaultListModel<String> model=new DefaultListModel<>();JList<String> list=new JList<>(model);p.add(new JScrollPane(list));p.setPreferredSize(new Dimension(470,250));JLabel status=new JLabel("Yerel ağdaki sunucular aranıyor…");p.add(status,BorderLayout.NORTH);new Thread(()->{for(String a:ArenaNet.discover())SwingUtilities.invokeLater(()->model.addElement(a));SwingUtilities.invokeLater(()->status.setText("Yerel ağ sunucuları / IP ile bağlan"));}).start();int n=JOptionPane.showOptionDialog(f,p,"SKYhic | Sunucular",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,new String[]{"Seçili sunucuya katıl","Sunucu kur","IP ile bağlan","Geri"},null);if(n==1){ArenaNet.Server server=new ArenaNet.Server(25565);server.start();choose(f,new ArenaNet("127.0.0.1",25565,server),false);}else if(n==0||n==2){String host=n==0?list.getSelectedValue():JOptionPane.showInputDialog(f,"Sunucu IP:");if(host!=null&&!host.isBlank())choose(f,new ArenaNet(host,25565,null),false);}}
    public static void main(String[] args){SwingUtilities.invokeLater(()->{JFrame f=new JFrame("SKYhic");f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);f.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){if(f.getContentPane() instanceof SkyBlock game&&!game.saveWorld())return;System.exit(0);}});f.setSize(1280,720);f.setMinimumSize(new Dimension(700,550));f.setLocationRelativeTo(null);accountName=profilePrefs().get("last","");home(f);f.setVisible(true);if(accountName.isBlank()||!profiles().contains(accountName)){while(!accountDialog(f)){if(JOptionPane.showConfirmDialog(f,"Oyunu kapatmak istiyor musun?","SKYhic",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){f.dispose();return;}}}home(f);});}
}

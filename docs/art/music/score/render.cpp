#include <algorithm>
#include <array>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <fstream>
#include <string>
#include <vector>
using namespace std;
constexpr int sr=44100, tableSize=16384;
constexpr double tau=6.283185307179586;
vector<float> leftBus, rightBus;
array<float,tableSize+1> sineTable;
uint32_t rng=1937;
double noise(){rng=1664525*rng+1013904223;return double(rng)/2147483648.-1.;}
double osc(double cycles){double phase=(cycles-floor(cycles))*tableSize;int n=int(phase);return sineTable[n]+(phase-n)*(sineTable[n+1]-sineTable[n]);}
struct PartialTable{
    array<float,tableSize+1> data{};
    void build(const vector<double>& weights){
        for(int i=0;i<tableSize;i++)
            for(size_t h=0;h<weights.size();h++)
                data[i]+=weights[h]*osc(double(i)*(h+1)/tableSize);
        data[tableSize]=data[0];
    }
    double read(double p)const{p=(p-floor(p))*tableSize;int k=int(p);return data[k]+(p-k)*(data[k+1]-data[k]);}
};
int main(int argc,char** argv){
    if (argc != 4) return 2;
    const int loopFrames = stoi(argv[3]);
    if (loopFrames < sr || loopFrames > 600*sr) return 2;
    leftBus.resize(loopFrames + sr*10);
    rightBus.resize(leftBus.size());
    for(int i=0;i<=tableSize;i++)sineTable[i]=sin(tau*i/tableSize);
    PartialTable brass, stringTone, reed, vowel;
    brass.build({.86,.57,.39,.31,.20,.12,.072,.058,.04,.032,.02});
    stringTone.build({.75,.42,.37,.22,.13,.15,.14,.085,.055,.052,.041,.04,.032,.035,.02,.015});
    reed.build({1,.09,.22,.055,.055,.05});
    vowel.build({.83,.36,.22,.11,.26,.32,.16,.08,.05});
    ifstream notes(argv[1]);
    double start,len,midi,amp,pan;string voice;int last=0;
    while(notes>>start>>len>>voice>>midi>>amp>>pan){
        double f=440*pow(2.,(midi-69)/12.);
        bool horn=voice=="horn",bow=voice=="bow",shortBow=voice=="short",bass=voice=="bass",choir=voice=="choir",winds=voice=="winds",bell=voice=="bell",harp=voice=="harp",drum=voice=="drum",wash=voice=="wash";
        bool flute=voice=="flute", cello=voice=="cello", organ=voice=="organ", glass=voice=="glass", hammer=voice=="hammer", metal=voice=="metal", marimba=voice=="marimba";
        // Longer bow changes and a gradual vibrato onset for the final encounter.
        bool solo=voice=="solo_cello", violins=voice=="cantabile", warmHorn=voice=="veiled_horn";
        bool lyrical=solo || violins || warmHorn;
        double tail=lyrical?.33:glass?2.2:metal?.6:marimba?.35:hammer?.60:bell?2.8:harp?1.2:wash?1.9:drum?.42:choir?.52:shortBow?.07:.19;
        double attack=lyrical?min(len*.37,warmHorn?.105:.088):flute?.085:cello?.085:organ?.06:horn?.071:bow?.11:bass?.068:choir?.26:winds?.06:shortBow?.015:.005;
        int count=(len+tail)*sr,begin=start*sr;
        if (begin < 0 || begin+count+2*sr >= int(leftBus.size())) return 3;
        double p=0,q=.16+.1*noise(),r=.32+.11*noise(),smoothed=0,offset=noise();
        const auto& table=horn?brass:choir?vowel:winds?reed:stringTone;
        for(int j=0;j<count;j++){
            double t=double(j)/sr;
            double vibrato=osc(4.9*t+offset)*min(1.,t*3.);
            double delta=f/sr*(1.+(bow?.003:.0017)*vibrato);
            p+=delta;q+=delta*1.0021;r+=delta*.9978;
            double env=min(1.,t/attack)*exp(-max(0.,t-len)*5./tail);
            double l=0,rr=0,n=noise();
            if (lyrical){
                double fadeIn=1-exp(-t*3.1);
                double vibratoDepth=fadeIn*(warmHorn?.00028:.00065);
                double middle=p+f*vibratoDepth*osc(4.6*t+offset);
                double wide=q+f*vibratoDepth*osc(5.15*t+.13+offset);
                double far=r+f*vibratoDepth*osc(4.82*t+.35+offset);
                const PartialTable& section=warmHorn?brass:stringTone;
                double bloom=.28+.40*(1-exp(-t*(warmHorn?4.:7.)));
                double line=(1-bloom)*osc(middle)+bloom*section.read(middle);
                if(solo) line+=.15*osc(2*middle);
                double outL=violins?.30:.15, outR=violins?.22:.12;
                l=(1-outL-outR)*line+outL*section.read(wide)+outR*section.read(far);
                rr=(1-outL-outR)*line+outR*section.read(wide)+outL*section.read(far);
                double arc=.78+.22*sin(3.14159*min(1.,t/len));
                l*=arc;rr*=arc;
            }else if (flute){
                smoothed+=.18*(n-smoothed);
                double breath=.075*exp(-t*11)+.012;
                l=rr=.95*osc(p)+.15*osc(2*p)+.12*osc(3*p)+breath*smoothed;
            }else if(cello){
                l=.57*stringTone.read(p)+.28*stringTone.read(q)+.24*osc(2*p)+.10*osc(3*p);
                rr=.57*stringTone.read(p)+.28*stringTone.read(r)+.24*osc(2*p)+.10*osc(3*p);
            }else if(organ){
                l=.63*osc(p)+.28*osc(2*q)+.21*osc(3*p)+.16*osc(4*r)+.065*osc(6*p);
                rr=.63*osc(p)+.28*osc(2*r)+.21*osc(3*p)+.16*osc(4*q)+.065*osc(6*p);
            }else if(hammer || metal || marimba || glass){
                double body=marimba?5.2:hammer?3.8:metal?6.:1.5;
                double overtone=metal?2.76:marimba?3.99:glass?2.47:2.01;
                l=rr=osc(p)*exp(-t*body)+(.42*osc(overtone*p)+.25*osc((metal?4.16:marimba?9.:glass?3.51:3.02)*p))*exp(-t*(body+4));
                if(hammer) {l+=.26*osc(q)*exp(-3.2*t);rr+=.26*osc(r)*exp(-3.2*t);}
                if(metal) l=rr=l+.3*n*exp(-t*58);
            }else if(bell || harp){
                double v=osc(p)*exp(-t*(bell?1.3:2.5))+.46*osc(p*(bell?2.008:2.))*exp(-t*3.2)+.24*osc(p*(bell?2.69:3.))*exp(-t*4.3)+.18*osc(p*(bell?4.13:4.))*exp(-t*6.);
                l=rr=v;
            }else if(drum){
                double phase=f*t+f*.012*(1-exp(-t*26));
                l=rr=(osc(phase)+.45*osc(1.51*phase)+.2*osc(1.99*phase)*exp(-t*7.))*exp(-t*5.5)+n*.28*exp(-t*50);
            }else if(wash){
                smoothed+=.32*(n-smoothed);l=rr=(n-smoothed)*exp(-t*2.4)*(.85+.15*osc(14*t));
            }else if(bass){
                l=rr=(osc(p)+.40*osc(2*p)+.19*osc(3*p)+.12*osc(4*p))*(1.+.045*osc(2*t));
            }else{
                double center=table.read(p), v1=table.read(q),v2=table.read(r);
                double shine=horn?.30+.61*(1-exp(-11*t)):1.;
                double onset=horn?.18*exp(-t*8.):0.;
                l=(.52*center+.36*v1+.12*v2)*shine+(1.-shine)*osc(p)+onset*osc(2*p);
                rr=(.52*center+.13*v1+.35*v2)*shine+(1.-shine)*osc(p)+onset*osc(2*p);
                if(shortBow){double decay=exp(-t*6);l*=decay;rr*=decay;}
                else {double swell=.84+.16*sin(3.14159*min(1.,t/len));l*=swell;rr*=swell;}
            }
            double gain=amp*env;
            leftBus[begin+j]+=gain*sqrt((1-pan)*.5)*l;
            rightBus[begin+j]+=gain*sqrt((1+pan)*.5)*rr;

        }
        last=max(last,begin+count);
    }
    // Eight delayed reflections feed an orthogonal feedback matrix for a diffuse hall tail.
    const int delays[]={1307,1597,1823,2017,2221,2477,2749,3083};
    vector<float> lines[8];array<double,8> filtered{};
    for(int k=0;k<8;k++)lines[k].resize(delays[k]);
    // Fold the tail over the opening so repeating the decoded cue preserves the hall.
    vector<float> mix(loopFrames*2);
    if (!notes.eof() || last==0) return 4;
    for(int i=0;i<last+sr*2;i++){
        double total=0,wetL=0,wetR=0;
        for(int k=0;k<8;k++){
            filtered[k]+=.43*(lines[k][i%delays[k]]-filtered[k]);total+=filtered[k];
            (k%2?wetL:wetR)+=filtered[k]*(k%4<2?1.:-1.);
        }
        for(int k=0;k<8;k++){
            double dry=(k%2?leftBus[i]:rightBus[i])*(k%4<2?1.:-1.);
            lines[k][i%delays[k]]=.28*dry+.80*(filtered[k]-.25*total);
        }
        float sample[2]={float(leftBus[i]+.34*wetL),float(rightBus[i]+.34*wetR)};
        int frame=(i%loopFrames)*2;
        mix[frame]+=sample[0];
        mix[frame+1]+=sample[1];
    }
    FILE* out=fopen(argv[2],"wb");
    if (!out) return 5;
    bool ok=fwrite(mix.data(),sizeof(float),mix.size(),out)==mix.size();
    return fclose(out)==0 && ok ? 0 : 6;
}

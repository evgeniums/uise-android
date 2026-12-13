/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// Prints the rectangles uise-desktop's albumLayout() gives for a fixed set of albums, one album per line:
//
//   mode;maxWidth;maxHeight;minTile;shrinkFloor;spacing;devicePixelRatio;sizes;total;rects
//
// sizes are WxH, rects x,y,w,h, both separated by spaces. See README.md.

#include <cstdint>
#include <cstdio>
#include <vector>

#include <uise/desktop/utils/albumlayout.hpp>

using namespace UISE_DESKTOP_NAMESPACE;

namespace {

using Sizes=std::vector<QSize>;

void dump(const Sizes& sizes, AlbumLayoutOptions options)
{
    for (auto mode : {AlbumLayoutMode::Wide,AlbumLayoutMode::PresetTemplates})
    {
        options.mode=mode;
        QSize total;
        const auto rects=albumLayout(sizes,options,&total);
        std::printf("%s;%d;%d;%d;%d;%d;%.17g;",
                    mode==AlbumLayoutMode::Wide ? "wide" : "presets",
                    options.maxWidth,options.maxHeight,options.minTile,options.shrinkFloor,options.spacing,
                    static_cast<double>(options.devicePixelRatio));
        for (size_t i=0;i<sizes.size();++i)
        {
            std::printf("%s%dx%d",i==0 ? "" : " ",sizes[i].width(),sizes[i].height());
        }
        std::printf(";%dx%d;",total.width(),total.height());
        for (size_t i=0;i<rects.size();++i)
        {
            std::printf("%s%d,%d,%d,%d",i==0 ? "" : " ",rects[i].x(),rects[i].y(),rects[i].width(),rects[i].height());
        }
        std::printf("\n");
    }
}

AlbumLayoutOptions box(int width, int height=420, qreal dpr=1.0, int shrinkFloor=0, int spacing=2)
{
    AlbumLayoutOptions options;
    options.maxWidth=width;
    options.maxHeight=height;
    options.devicePixelRatio=dpr;
    options.shrinkFloor=shrinkFloor;
    options.spacing=spacing;
    return options;
}

// The albums of uise-desktop's test/utils/testalbumlayout.cpp.
void dumpDesktopCases()
{
    const Sizes realWorldMix{{100,100},{2048,2048},{1599,2048},{100,100},{2048,2048},{442,311},{100,100},{473,454}};
    const Sizes tenMixed{{1600,900},{600,1200},{1500,850},{650,1250},{1000,1000},
                         {1200,800},{800,1200},{1600,900},{900,900},{1400,1000}};
    const std::vector<Sizes> small{
        {{1600,900},{1600,900}},
        {{1600,900},{700,1000}},
        {{700,1000},{700,1000}},
        {{700,1000},{700,1000},{1600,900}},
        {{1000,1000},{1600,900},{1600,900}},
        {{1600,1200},{1600,1200},{1600,1200}},
        {{2000,600},{700,1000},{1000,1050}},
        {{1600,900},{600,1200},{1500,850},{650,1250}},
        {{1600,1200},{1600,1200},{1600,1200},{1600,1200}},
        {{700,1000},{700,1000},{700,1000},{700,1000}},
        {{1600,900},{600,1200},{1500,850},{650,1250},{1000,1000}},
        {{200,200},{290,380},{380,290},{200,380},{290,200},{380,200},{200,290}},
    };
    for (const auto& sizes : small)
    {
        for (int width : {320,420,590})
        {
            dump(sizes,box(width));
        }
    }

    for (const auto& sizes : std::vector<Sizes>{{{1600,900}},{{700,1000}},{{2000,2000}},{{-1,-1}},
                                                {{700,1000},{1000,1050},{2000,600}}})
    {
        dump(sizes,box(420));
    }

    const Sizes thumbs{{60,45},{70,50},{55,40},{65,48},{60,44}};
    auto withPhoto=thumbs;
    withPhoto.push_back({1600,900});
    for (const auto& sizes : {thumbs,withPhoto})
    {
        dump(sizes,box(420,420,1.0));
        dump(sizes,box(420,420,1.0,100));
        dump(sizes,box(420,420,0));
    }

    dump({{100,100}},box(420,420,1.0));
    dump({{200,200}},box(420,420,2.0));
    dump({{30,30}},box(420,420,1.0));

    for (qreal dpr : {1.0,2.0})
    {
        dump({{100,100},{2048,2048},{100,100},{2048,1365},{100,100},{1600,1200}},box(420,420,dpr));
    }

    for (int count : {4,10})
    {
        const Sizes tall(static_cast<size_t>(count),QSize(700,1000));
        dump(tall,box(420,420));
        dump(tall,box(200,1000));
        dump(tall,box(1000,300));
    }

    dump({{1600,900},{0,0},{700,1000}},box(420));
    for (int width : {320,420,590,800})
    {
        dump(realWorldMix,box(width,420,2.0));
    }

    for (int count : {1,2,3,4,5})
    {
        const Sizes placeholders(static_cast<size_t>(count),QSize(0,0));
        dump(placeholders,box(212,count==1 ? 105 : 212));
    }

    for (int count : {25,60})
    {
        Sizes many;
        for (int i=0;i<count;++i)
        {
            many.push_back(tenMixed[static_cast<size_t>(i)%tenMixed.size()]);
        }
        dump(many,box(420));
    }

    dump({{1600,900},{700,1000},{1000,1000}},box(50));
    dump(tenMixed,box(420));
    dump(Sizes(3,QSize(700,1000)),box(420));
    dump(Sizes(7,QSize(1000,1000)),box(420));
    dump(Sizes(10,QSize(700,1000)),box(420));
    dump({{700,1000},{720,1000}},box(420));
    dump({{1600,900},{1000,1000},{700,1000},{1200,800}},box(420));
    dump({{700,1000},{1600,900},{1000,1000},{1600,900}},box(420));
    dump({{1000,1000},{1600,900},{600,1200},{1500,850}},box(420));
    dump({{396,178}},box(420,420,2.0,60));
    dump({{40,20}},box(420,420,2.0,60));
    dump({{4000,1000}},box(420,420,2.0,60));
    dump(thumbs,box(420,420,1.0,100));
}

// A generator of its own, so that the albums do not depend on the standard library.
class Random
{
    public:

        explicit Random(uint64_t seed) : m_state(seed) {}

        int upTo(int bound)
        {
            m_state=m_state*6364136223846793005ULL+1442695040888963407ULL;
            return static_cast<int>((m_state>>33)%static_cast<uint64_t>(bound));
        }

        int between(int low, int high)
        {
            return low+upTo(high-low+1);
        }

    private:

        uint64_t m_state;
};

void dumpRandomCases()
{
    const std::vector<QSize> boxes{{320,320},{420,420},{590,420},{200,600},{1000,300},{50,420},{360,420},{274,420}};
    const std::vector<int> spacings{0,2,8};
    const std::vector<double> ratios{0,1,2,2.625,2.75,3};

    Random random(20261214);
    for (int iteration=0;iteration<300;++iteration)
    {
        const int count=(iteration%40==39) ? 25 : (iteration%3==0 ? random.between(5,20) : random.between(1,5));
        Sizes sizes;
        for (int i=0;i<count;++i)
        {
            const int kind=random.upTo(10);
            if (kind==0)
            {
                sizes.emplace_back(random.between(30,120),random.between(30,120));
            }
            else if (kind==1)
            {
                sizes.emplace_back(0,0);
            }
            else if (kind==2)
            {
                // equal sizes make equal costs, where the order of the search decides
                sizes.emplace_back(1600,1200);
            }
            else
            {
                const int height=random.between(600,3000);
                sizes.emplace_back(qMax(1,height*random.between(30,350)/100),height);
            }
        }
        // an album of thumbnails only, now and then, for the uniform shrink
        if (iteration%11==0)
        {
            for (auto& size : sizes)
            {
                size=QSize(random.between(20,160),random.between(20,160));
            }
        }

        const auto bounds=boxes[static_cast<size_t>(random.upTo(static_cast<int>(boxes.size())))];
        auto options=box(bounds.width(),bounds.height(),
                         ratios[static_cast<size_t>(random.upTo(static_cast<int>(ratios.size())))],
                         random.upTo(3)==0 ? random.between(40,120) : 0,
                         spacings[static_cast<size_t>(random.upTo(static_cast<int>(spacings.size())))]);
        if (random.upTo(8)==0)
        {
            options.minTile=random.between(1,140);
        }
        dump(sizes,options);
    }
}

}

int main()
{
    std::printf("# Generated by tools/album-reference/generate.sh from uise-desktop's album layout. Do not edit.\n");
    dumpDesktopCases();
    dumpRandomCases();
    return 0;
}

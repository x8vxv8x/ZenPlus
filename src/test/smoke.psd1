@{
    nbtChain=@{group='positive';case='core';output=@('ZP nbt chain 7:2:5','ZP nbt bytecode true','ZP nbt plan 5','ZP nbt depth 19:3')}
    localUuid=@{group='positive';case='core';output=@('ZP uuid false:false','ZP uuid false:true')}
    decimal=@{group='positive';case='core';output=@('ZP decimal 0.5:0.33:true:9223372036854775808','ZP third 0.3333333333333333333333333333333333')}
    bigInteger=@{group='positive';case='core';output=@('ZP big 9223372036854775808:8:true:255')}
    nativeMatch=@{group='positive';case='core';output=@('ZP item true:false:false:true:true','ZP block true:false:true:true','ZP entity false:false:false')}
    damage=@{group='positive';case='core';output=@('ZP damage 8.0:12.5:10.0','ZP locals 2.0:0.099999994')}
    named=@{group='positive';case='core';output=@('ZP named 241:3:749:123')}
    narrow=@{group='positive';case='core';output=@('ZP narrow minecraft:stone:minecraft:stone:other')}
    unknownarg=@{group='types';case='types';error=':2 > ZP410 unknown parameter'}
    duparg=@{group='types';case='types';error=':2 > ZP410 duplicate parameter'}
    missingarg=@{group='types';case='types';error=':2 > ZP410 missing parameter'}
    orderarg=@{group='types';case='types';error=':2 > ZP410 unexpected positional'}
    partition=@{group='positive';case='core';output=@('ZP split 4:3,1:0:x/y:1','ZP matching 0:7:4','ZP flags true')}
    badgroup=@{group='parse';case='diagnostics';error=':2 -- ZP622'}
    badmatching=@{group='types';case='types';error=':2 > ZP620'}
    explain=@{group='positive';case='core';output=@('ZP explain true:false:skipped:true:2','ZP skipped skipped:false:5')}
    badexplain=@{group='types';case='types';error=':2 > ZP610'}
    foundation=@{group='positive';case='core';output=@('ZP foundation 16.0:2:3:4')}
    nonNumeric=@{group='types';case='types';error=':2 > ZP201'}
    safe=@{group='positive';case='core';output=@('ZP branch hit:2:1','ZP safe 4:6:3:7:c','ZP cast hello:missing','ZP direct hello:missing','ZP numeric 42:7')}
    exhaustive=@{group='parse';case='diagnostics';error=':2 -- ZP603'}
    badindex=@{group='types';case='types';error=':2 > ZP601'}
    core=@{group='positive';case='core';output=@(
        'ZP native'
        'ZP core 2:3:n4,n16'
        'ZP eval 1:1:1:1'
        'ZP arrays v2/v3:2:10:0'
        'ZP short 6'
        'ZP inner ++ => **'
        'ZP template 1024'
        'ZP typed 4:4.0:2'
        'ZP callback 8:42'
        'ZP infer 1.5:1.0:1.0'
        'ZP lambda 12:3:9:5:9'
        'ZP containers 7:8:2:1'
        'ZP aggregate 2,4,6:2:3:7'
        'ZP indexed 7/5/3/1:6:1'
        'ZP nested 8:0:1,3,5,7:6'
    )}
    power=@{group='positive';case='power';output=@('ZP values 512.0,4.0,0.5,25.0')}
    error=@{group='parse';case='error';error=':1 -- Invalid expression'}
    cycle=@{group='parse';case='diagnostics';error=':2 -- ZP301'}
    number=@{group='parse';case='diagnostics';error=':2 -- ZP101'}
    arrow=@{group='parse';case='diagnostics';error=':2 -- Invalid expression'}
    repeated=@{group='parse';case='diagnostics';error=':2 -- ZP401'}
    member=@{group='types';case='types';error=':3 > int value has no members'}
    update=@{group='types';case='types';error=':2 > value cannot be changed'}
    callback=@{group='types';case='types';error=':2 > map expected a function'}
    duplicate=@{group='types';case='types';error=':2 > Value already defined in this scope'}
    arity=@{group='types';case='types';error=':2 > ZP402'}
    ambiguous=@{group='types';case='types';error=':2 > ZP402'}
    flat=@{group='types';case='types';error=':2 > ZP501'}
}
